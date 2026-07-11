package com.example.boss.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.collector.JobPlatformCollector;
import com.example.boss.collector.JobPlatformCollectorRegistry;
import com.example.boss.config.CollectorProperties;
import com.example.boss.dto.CollectionReadinessResponse;
import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.dto.CollectionTaskQueryRequest;
import com.example.boss.dto.CollectionTaskRunResponse;
import com.example.boss.dto.CollectionTaskSummaryResponse;
import com.example.boss.dto.CreateCollectionTaskRequest;
import com.example.boss.dto.PageResponse;
import com.example.boss.dto.PlatformCollectionReadinessResponse;
import com.example.boss.dto.QuickStartCollectionRequest;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.domain.CollectionRunMetricSanitizer;
import com.example.boss.domain.CollectionTaskStatusAggregator;
import com.example.boss.domain.TaskStatusSanitizer;
import com.example.boss.domain.TriggerTypeSanitizer;
import com.example.boss.entity.CollectionTaskEntity;
import com.example.boss.entity.CollectionTaskRunEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.enums.CollectionMode;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import com.example.boss.enums.TriggerType;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.CollectionTaskRepository;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.repository.SearchConditionRepository;
import com.example.boss.service.CollectedJobPersistenceService;
import com.example.boss.service.CollectionTaskService;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Default collection task service with an honest pre-collector state machine.
 */
@Service
public class CollectionTaskServiceImpl implements CollectionTaskService {

    private static final Integer DEFAULT_PAGE_NO = 1;

    private static final Integer DEFAULT_PAGE_SIZE = 20;

    private static final Integer MAX_PAGE_SIZE = 100;

    private static final Integer DEFAULT_TARGET_LIMIT = 300;

    private static final DateTimeFormatter TASK_NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final CollectionTaskRepository collectionTaskRepository;

    private final PlatformRepository platformRepository;

    private final DirectionRepository directionRepository;

    private final SearchConditionRepository searchConditionRepository;

    private final JobPlatformCollectorRegistry collectorRegistry;

    private final CollectedJobPersistenceService collectedJobPersistenceService;

    private final CollectorProperties collectorProperties;

    /**
     * Creates the collection task service.
     *
     * @param collectionTaskRepository collection task repository
     * @param platformRepository platform repository
     * @param directionRepository direction repository
     * @param searchConditionRepository search condition repository
     * @param collectorRegistry platform collector registry
     * @param collectedJobPersistenceService collected job persistence service
     * @param collectorProperties collector runtime properties
     */
    public CollectionTaskServiceImpl(CollectionTaskRepository collectionTaskRepository,
                                     PlatformRepository platformRepository,
                                     DirectionRepository directionRepository,
                                     SearchConditionRepository searchConditionRepository,
                                     JobPlatformCollectorRegistry collectorRegistry,
                                     CollectedJobPersistenceService collectedJobPersistenceService,
                                     CollectorProperties collectorProperties) {
        this.collectionTaskRepository = collectionTaskRepository;
        this.platformRepository = platformRepository;
        this.directionRepository = directionRepository;
        this.searchConditionRepository = searchConditionRepository;
        this.collectorRegistry = collectorRegistry;
        this.collectedJobPersistenceService = collectedJobPersistenceService;
        this.collectorProperties = collectorProperties;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectionTaskDetailResponse create(CreateCollectionTaskRequest request) {
        return createTask(request.getPlatformIds(), request.getDirectionIds(), request.getTargetLimit(), TriggerType.MANUAL);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectionTaskDetailResponse quickStart(QuickStartCollectionRequest request) {
        CollectionReadinessResponse readiness = readiness();
        if (!Boolean.TRUE.equals(readiness.getCanStartTask())) {
            String reason = readiness.getBlockingReasons().isEmpty()
                    ? "采集环境未就绪"
                    : String.join("；", readiness.getBlockingReasons());
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "一键采集未就绪：" + reason);
        }
        Integer requestedTargetLimit = request == null ? null : request.getTargetLimit();
        Integer targetLimit = requestedTargetLimit == null ? collectorTargetLimit() : requestedTargetLimit;
        return createTask(List.of(), List.of(), targetLimit, TriggerType.MANUAL);
    }

    @Override
    public CollectionReadinessResponse readiness() {
        List<JobPlatformEntity> platforms = enabledPlatforms();
        List<JobDirectionEntity> directions = enabledDirections();
        List<SearchConditionEntity> conditions = enabledSearchConditions(directions);
        List<String> blockingReasons = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> nextActions = new ArrayList<>();
        if (platforms.isEmpty()) {
            blockingReasons.add("没有启用的招聘平台");
        }
        if (directions.isEmpty()) {
            blockingReasons.add("没有启用的岗位方向");
        }
        if (conditions.isEmpty()) {
            blockingReasons.add("启用的岗位方向下没有启用的搜索条件");
        }
        BrowserDirectoryStatus browserDirectoryStatus = browserDirectoryStatus();
        boolean bossPlatformEnabled = platforms.stream().anyMatch(platform -> "boss".equals(platform.getCode()));
        boolean bossExternalSettingEnabled = Boolean.TRUE.equals(collectorProperties.getBossExternalEnabled());
        boolean bossExternalEnabled = bossPlatformEnabled && bossExternalSettingEnabled;
        boolean bossExternalCommandConfigured = StringUtils.hasText(collectorProperties.getBossExternalCommand());
        CommandAvailabilityStatus bossExternalCommandStatus = bossExternalCommandStatus(bossExternalSettingEnabled);
        List<PlatformCollectionReadinessResponse> platformReadiness = platforms.stream()
                .map(platform -> platformReadiness(
                        platform,
                        browserDirectoryStatus,
                        bossExternalSettingEnabled,
                        bossExternalCommandConfigured,
                        bossExternalCommandStatus))
                .toList();
        boolean canCreateTask = blockingReasons.isEmpty();
        for (PlatformCollectionReadinessResponse platformStatus : platformReadiness) {
            if (!Boolean.TRUE.equals(platformStatus.getReady())) {
                blockingReasons.add(platformStatus.getPlatformName() + " 未就绪：" + platformStatus.getStatusMessage());
                if (StringUtils.hasText(platformStatus.getNextAction())
                        && !nextActions.contains(platformStatus.getNextAction())) {
                    nextActions.add(platformStatus.getNextAction());
                }
            }
        }
        if (bossExternalEnabled && bossExternalCommandStatus.available()) {
            warnings.add("BOSS 直聘将通过外部 worker 采集，请确保本机已启动并登录对应 Chrome/CDP 会话");
        }
        boolean canStartTask = canCreateTask
                && platformReadiness.stream().allMatch(status -> Boolean.TRUE.equals(status.getReady()));
        if (canStartTask) {
            nextActions.add("可以点击一键全范围采集，系统会覆盖全部启用平台、方向和搜索条件");
        }
        return CollectionReadinessResponse.builder()
                .canStartTask(canStartTask)
                .canCreateTask(canCreateTask)
                .readyForRealCollection(canStartTask)
                .realCollectionEnabled(Boolean.TRUE.equals(collectorProperties.getRealEnabled()))
                .browserUserDataDirConfigured(browserDirectoryStatus.configured())
                .browserUserDataDirExists(browserDirectoryStatus.exists())
                .browserUserDataDirReadable(browserDirectoryStatus.readable())
                .browserWindowVisible(!Boolean.TRUE.equals(collectorProperties.getHeadless()))
                .bossExternalCollectorEnabled(bossExternalSettingEnabled)
                .bossExternalCollectorCommandConfigured(bossExternalCommandConfigured)
                .bossExternalCollectorCommandAvailable(bossExternalCommandStatus.available())
                .bossExternalCollectorCommandCheckMessage(bossExternalCommandStatus.message())
                .browserUserDataDir(valueOrEmpty(collectorProperties.getUserDataDir()))
                .enabledPlatformCount(platforms.size())
                .enabledDirectionCount(directions.size())
                .enabledSearchConditionCount(conditions.size())
                .plannedRunCount(platforms.size() * conditions.size())
                .defaultTargetLimit(collectorTargetLimit())
                .platformNames(platforms.stream().map(JobPlatformEntity::getName).map(this::valueOrEmpty).toList())
                .directionNames(directions.stream().map(JobDirectionEntity::getName).map(this::valueOrEmpty).toList())
                .platformReadiness(platformReadiness)
                .blockingReasons(blockingReasons)
                .warnings(warnings)
                .nextActions(nextActions)
                .build();
    }

    /**
     * Calculates the active collection mode and local configuration readiness for one platform.
     *
     * @param platform enabled platform
     * @param browserDirectoryStatus shared browser directory status
     * @param bossExternalEnabled whether BOSS external collection is enabled
     * @param bossExternalCommandConfigured whether the BOSS command is configured
     * @param bossExternalCommandStatus BOSS command static check result
     * @return platform readiness response
     */
    private PlatformCollectionReadinessResponse platformReadiness(
            JobPlatformEntity platform,
            BrowserDirectoryStatus browserDirectoryStatus,
            boolean bossExternalEnabled,
            boolean bossExternalCommandConfigured,
            CommandAvailabilityStatus bossExternalCommandStatus) {
        String platformCode = valueOrEmpty(platform.getCode());
        CollectionMode collectionMode = "boss".equals(platformCode) && bossExternalEnabled
                ? CollectionMode.EXTERNAL_WORKER
                : CollectionMode.AUTHORIZED_BROWSER;
        if (collectorRegistry.get(platformCode) == null) {
            String platformCodeLabel = StringUtils.hasText(platformCode) ? platformCode : "空";
            return platformReadinessResponse(
                    platform,
                    collectionMode,
                    false,
                    "未注册平台采集器（平台代码：" + platformCodeLabel + "）",
                    "在后端注册 platformCode() 为 " + platformCodeLabel + " 的 JobPlatformCollector，或停用该平台");
        }
        if ("boss".equals(platformCode) && bossExternalEnabled) {
            if (!bossExternalCommandConfigured) {
                return platformReadinessResponse(
                        platform,
                        CollectionMode.EXTERNAL_WORKER,
                        false,
                        "外部 worker 命令未配置",
                        "在系统设置中填写 BOSS 外部 worker 命令，或关闭 BOSS 外部 worker");
            }
            if (!bossExternalCommandStatus.available()) {
                return platformReadinessResponse(
                        platform,
                        CollectionMode.EXTERNAL_WORKER,
                        false,
                        bossExternalCommandStatus.message(),
                        "检查本地 worker 命令、脚本路径和 Python/Node 等运行环境后再开始采集");
            }
            return platformReadinessResponse(
                    platform,
                    CollectionMode.EXTERNAL_WORKER,
                    true,
                    bossExternalCommandStatus.message(),
                    "");
        }
        if (!Boolean.TRUE.equals(collectorProperties.getRealEnabled())) {
            return platformReadinessResponse(
                    platform,
                    CollectionMode.AUTHORIZED_BROWSER,
                    false,
                    "真实页面采集未开启",
                    "在系统设置中开启真实平台采集");
        }
        if (!browserDirectoryStatus.configured()) {
            return platformReadinessResponse(
                    platform,
                    CollectionMode.AUTHORIZED_BROWSER,
                    false,
                    "浏览器用户数据目录未配置",
                    "填写已登录招聘平台的 Chrome 或 Edge 用户数据目录");
        }
        if (!browserDirectoryStatus.exists() || !browserDirectoryStatus.readable()) {
            return platformReadinessResponse(
                    platform,
                    CollectionMode.AUTHORIZED_BROWSER,
                    false,
                    "浏览器用户数据目录不存在或不可读",
                    "确认浏览器用户数据目录路径正确，并先用该浏览器登录招聘平台");
        }
        return platformReadinessResponse(
                platform,
                CollectionMode.AUTHORIZED_BROWSER,
                true,
                "授权浏览器采集配置已就绪",
                "");
    }

    /**
     * Builds one stable platform readiness response.
     *
     * @param platform platform entity
     * @param collectionMode selected collection mode
     * @param ready whether local configuration is ready
     * @param statusMessage readiness explanation
     * @param nextAction actionable setup instruction
     * @return platform readiness response
     */
    private PlatformCollectionReadinessResponse platformReadinessResponse(
            JobPlatformEntity platform,
            CollectionMode collectionMode,
            boolean ready,
            String statusMessage,
            String nextAction) {
        return PlatformCollectionReadinessResponse.builder()
                .platformId(platform.getId() == null ? 0L : platform.getId())
                .platformCode(valueOrEmpty(platform.getCode()))
                .platformName(valueOrEmpty(platform.getName()))
                .collectionMode(collectionMode)
                .ready(ready)
                .statusMessage(valueOrEmpty(statusMessage))
                .nextAction(valueOrEmpty(nextAction))
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectionTaskDetailResponse createScheduled(Integer targetLimit) {
        return createTask(List.of(), List.of(), targetLimit, TriggerType.SCHEDULED);
    }

    private CollectionTaskDetailResponse createTask(List<Long> platformIds,
                                                    List<Long> directionIds,
                                                    Integer requestedTargetLimit,
                                                    TriggerType triggerType) {
        CreateCollectionTaskRequest request = CreateCollectionTaskRequest.builder()
                .platformIds(platformIds)
                .directionIds(directionIds)
                .targetLimit(requestedTargetLimit)
                .build();
        int targetLimit = request.getTargetLimit() == null ? DEFAULT_TARGET_LIMIT : request.getTargetLimit();
        List<JobPlatformEntity> platforms = resolvePlatforms(request.getPlatformIds());
        List<JobDirectionEntity> directions = resolveDirections(request.getDirectionIds());
        List<SearchConditionEntity> conditions = resolveSearchConditions(directions);
        LocalDateTime now = LocalDateTime.now();

        CollectionTaskEntity task = new CollectionTaskEntity();
        task.setTaskNo(generateTaskNo(now));
        task.setTriggerType(triggerType.name());
        task.setTaskDate(LocalDate.now());
        task.setStatus(TaskStatus.PENDING.name());
        task.setTotalFetched(0);
        task.setTotalSaved(0);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        collectionTaskRepository.insertTask(task);

        collectionTaskRepository.insertRuns(buildRuns(task.getId(), platforms, conditions, now));
        executeRunnableRuns(task, targetLimit);
        return detail(task.getId());
    }

    @Override
    public PageResponse<CollectionTaskSummaryResponse> page(CollectionTaskQueryRequest request) {
        validatePageRequest(request);
        Page<CollectionTaskEntity> page = collectionTaskRepository.pageTasks(
                normalizedPageNo(request),
                normalizedPageSize(request),
                request.getStatus(),
                request.getStartDate(),
                request.getEndDate());
        return PageResponse.<CollectionTaskSummaryResponse>builder()
                .records(page.getRecords().stream().map(this::toSummaryResponse).toList())
                .pageNo((int) page.getCurrent())
                .pageSize((int) page.getSize())
                .total(page.getTotal())
                .build();
    }

    @Override
    public CollectionTaskDetailResponse detail(Long id) {
        CollectionTaskEntity task = requireTask(id);
        List<CollectionTaskRunEntity> runs = collectionTaskRepository.listRunsByTaskId(id);
        return toDetailResponse(task, runs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectionTaskDetailResponse resume(Long id) {
        CollectionTaskEntity task = requireTask(id);
        TaskStatus status = parseTaskStatus(task.getStatus());
        if (status != TaskStatus.WAITING_MANUAL && status != TaskStatus.PARTIAL_SUCCESS) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "仅等待人工处理或部分成功的采集任务允许继续");
        }

        executeRunnableRuns(task, DEFAULT_TARGET_LIMIT);
        return detail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectionTaskDetailResponse cancel(Long id) {
        CollectionTaskEntity task = requireTask(id);
        TaskStatus status = parseTaskStatus(task.getStatus());
        if (status != TaskStatus.PENDING && status != TaskStatus.RUNNING && status != TaskStatus.WAITING_MANUAL) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "仅待执行、执行中或等待人工处理的采集任务允许取消");
        }

        LocalDateTime now = LocalDateTime.now();
        List<CollectionTaskRunEntity> runs = collectionTaskRepository.listRunsByTaskId(id);
        for (CollectionTaskRunEntity run : runs) {
            TaskStatus runStatus = parseTaskStatus(run.getStatus());
            if (runStatus == TaskStatus.PENDING
                    || runStatus == TaskStatus.RUNNING
                    || runStatus == TaskStatus.WAITING_MANUAL) {
                run.setStatus(TaskStatus.CANCELED.name());
                run.setFailureType("");
                run.setFailureMessage("用户取消采集任务");
                run.setManualActionHint("");
                run.setFinishedAt(now);
                run.setUpdatedAt(now);
                collectionTaskRepository.updateRun(run);
            }
        }

        task.setStatus(TaskStatus.CANCELED.name());
        task.setFinishedAt(now);
        task.setFailureMessage("用户取消采集任务");
        task.setUpdatedAt(now);
        collectionTaskRepository.updateTask(task);
        return detail(id);
    }

    private List<JobPlatformEntity> resolvePlatforms(List<Long> requestedIds) {
        List<JobPlatformEntity> enabledPlatforms = enabledPlatforms();
        if (requestedIds.isEmpty()) {
            if (enabledPlatforms.isEmpty()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "没有启用的招聘平台");
            }
            return enabledPlatforms;
        }
        Set<Long> requestedIdSet = new HashSet<>(requestedIds);
        List<JobPlatformEntity> selected = enabledPlatforms.stream()
                .filter(platform -> requestedIdSet.contains(platform.getId()))
                .toList();
        assertAllRequestedIdsSelected("平台不存在或未启用", requestedIdSet, selected.stream()
                .map(JobPlatformEntity::getId)
                .collect(Collectors.toSet()));
        return selected;
    }

    private List<JobDirectionEntity> resolveDirections(List<Long> requestedIds) {
        List<JobDirectionEntity> enabledDirections = enabledDirections();
        if (requestedIds.isEmpty()) {
            if (enabledDirections.isEmpty()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "没有启用的岗位方向");
            }
            return enabledDirections;
        }
        Set<Long> requestedIdSet = new HashSet<>(requestedIds);
        List<JobDirectionEntity> selected = enabledDirections.stream()
                .filter(direction -> requestedIdSet.contains(direction.getId()))
                .toList();
        assertAllRequestedIdsSelected("岗位方向不存在或未启用", requestedIdSet, selected.stream()
                .map(JobDirectionEntity::getId)
                .collect(Collectors.toSet()));
        return selected;
    }

    private List<SearchConditionEntity> resolveSearchConditions(List<JobDirectionEntity> directions) {
        List<SearchConditionEntity> conditions = enabledSearchConditions(directions);
        if (conditions.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "选中的岗位方向没有启用的搜索条件");
        }
        return conditions;
    }

    private List<JobPlatformEntity> enabledPlatforms() {
        return platformRepository.listAll().stream()
                .filter(platform -> Boolean.TRUE.equals(platform.getEnabled()))
                .toList();
    }

    private List<JobDirectionEntity> enabledDirections() {
        return directionRepository.listAll().stream()
                .filter(direction -> Boolean.TRUE.equals(direction.getEnabled()))
                .toList();
    }

    private List<SearchConditionEntity> enabledSearchConditions(List<JobDirectionEntity> directions) {
        Set<Long> directionIds = directions.stream()
                .map(JobDirectionEntity::getId)
                .collect(Collectors.toSet());
        return searchConditionRepository.list(null, true).stream()
                .filter(condition -> directionIds.contains(condition.getDirectionId()))
                .sorted(Comparator.comparing(SearchConditionEntity::getDirectionId)
                        .thenComparing(SearchConditionEntity::getId))
                .toList();
    }

    private BrowserDirectoryStatus browserDirectoryStatus() {
        String userDataDir = collectorProperties.getUserDataDir();
        if (!StringUtils.hasText(userDataDir)) {
            return new BrowserDirectoryStatus(false, false, false);
        }
        try {
            Path path = Path.of(userDataDir.trim());
            return new BrowserDirectoryStatus(true, Files.isDirectory(path), Files.isReadable(path));
        } catch (InvalidPathException exception) {
            return new BrowserDirectoryStatus(true, false, false);
        }
    }

    private CommandAvailabilityStatus bossExternalCommandStatus(boolean bossExternalEnabled) {
        if (!bossExternalEnabled) {
            return new CommandAvailabilityStatus(false, "BOSS 外部 worker 未启用");
        }
        String command = collectorProperties.getBossExternalCommand();
        if (!StringUtils.hasText(command)) {
            return new CommandAvailabilityStatus(false, "BOSS 外部 worker 命令未配置");
        }
        List<String> parts = splitCommand(command);
        if (parts.isEmpty()) {
            return new CommandAvailabilityStatus(false, "BOSS 外部 worker 命令为空");
        }
        String entry = parts.get(0);
        if (!commandEntryAvailable(entry)) {
            return new CommandAvailabilityStatus(false, "命令入口不存在或当前进程不可读取: " + entry);
        }
        PathCheck scriptPath = firstLocalScriptPath(parts);
        if (scriptPath.missing()) {
            return new CommandAvailabilityStatus(false, "本地 worker 脚本不存在或当前进程不可读取: " + scriptPath.displayPath());
        }
        if (scriptPath.checked()) {
            return new CommandAvailabilityStatus(true, "已找到本地 worker 脚本: " + scriptPath.displayPath());
        }
        return new CommandAvailabilityStatus(true, "命令入口已找到；未发现可静态校验的本地脚本路径");
    }

    private boolean commandEntryAvailable(String entry) {
        if (looksLikeLocalPath(entry)) {
            PathStatus pathStatus = pathStatus(entry);
            return pathStatus.exists() && pathStatus.readable();
        }
        return executableExistsInPath(entry);
    }

    private PathCheck firstLocalScriptPath(List<String> parts) {
        for (int index = 1; index < parts.size(); index++) {
            String part = parts.get(index);
            if (looksLikeLocalScriptPath(part)) {
                PathStatus pathStatus = pathStatus(part);
                if (!pathStatus.exists() || !pathStatus.readable()) {
                    return new PathCheck(true, true, part);
                }
                return new PathCheck(true, false, part);
            }
        }
        return new PathCheck(false, false, "");
    }

    private boolean looksLikeLocalScriptPath(String value) {
        if (!looksLikeLocalPath(value)) {
            return false;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.endsWith(".py")
                || lower.endsWith(".js")
                || lower.endsWith(".mjs")
                || lower.endsWith(".cjs")
                || lower.endsWith(".jar")
                || lower.endsWith(".exe")
                || lower.endsWith(".cmd")
                || lower.endsWith(".bat")
                || lower.endsWith(".ps1")
                || lower.endsWith(".sh");
    }

    private boolean looksLikeLocalPath(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String trimmed = value.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false;
        }
        return trimmed.startsWith(".")
                || trimmed.startsWith("/")
                || trimmed.startsWith("\\")
                || trimmed.contains("/")
                || trimmed.contains("\\")
                || trimmed.matches("^[A-Za-z]:.*");
    }

    private PathStatus pathStatus(String rawPath) {
        try {
            Path path = Path.of(rawPath.trim());
            return new PathStatus(Files.exists(path), Files.isReadable(path));
        } catch (InvalidPathException exception) {
            return new PathStatus(false, false);
        }
    }

    private boolean executableExistsInPath(String command) {
        String path = System.getenv("PATH");
        if (!StringUtils.hasText(path)) {
            return false;
        }
        List<String> executableNames = executableCandidateNames(command);
        for (String pathEntry : path.split(java.io.File.pathSeparator)) {
            if (!StringUtils.hasText(pathEntry)) {
                continue;
            }
            for (String executableName : executableNames) {
                try {
                    Path candidate = Path.of(pathEntry, executableName);
                    if (Files.exists(candidate) && Files.isReadable(candidate)) {
                        return true;
                    }
                } catch (InvalidPathException exception) {
                    // Ignore malformed PATH entries.
                }
            }
        }
        return false;
    }

    private List<String> executableCandidateNames(String command) {
        if (command.contains(".")) {
            return List.of(command);
        }
        String pathext = System.getenv("PATHEXT");
        if (!StringUtils.hasText(pathext)) {
            return List.of(command);
        }
        List<String> candidates = new ArrayList<>();
        candidates.add(command);
        for (String extension : pathext.split(";")) {
            if (StringUtils.hasText(extension)) {
                candidates.add(command + extension.toLowerCase(Locale.ROOT));
                candidates.add(command + extension.toUpperCase(Locale.ROOT));
            }
        }
        return candidates;
    }

    private List<String> splitCommand(String command) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int index = 0; index < command.length(); index++) {
            char value = command.charAt(index);
            if (value == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (value == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (Character.isWhitespace(value) && !inSingleQuote && !inDoubleQuote) {
                if (!current.isEmpty()) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(value);
            }
        }
        if (!current.isEmpty()) {
            parts.add(current.toString());
        }
        return parts;
    }

    private int collectorTargetLimit() {
        Integer targetLimit = collectorProperties.getTargetLimit();
        return targetLimit == null ? DEFAULT_TARGET_LIMIT : Math.max(1, Math.min(1000, targetLimit));
    }

    private void assertAllRequestedIdsSelected(String message, Set<Long> requestedIds, Set<Long> selectedIds) {
        if (!selectedIds.containsAll(requestedIds)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, message);
        }
    }

    private List<CollectionTaskRunEntity> buildRuns(Long taskId,
                                                    List<JobPlatformEntity> platforms,
                                                    List<SearchConditionEntity> conditions,
                                                    LocalDateTime now) {
        List<CollectionTaskRunEntity> runs = new ArrayList<>();
        for (JobPlatformEntity platform : platforms) {
            for (SearchConditionEntity condition : conditions) {
                CollectionTaskRunEntity run = new CollectionTaskRunEntity();
                run.setTaskId(taskId);
                run.setPlatformId(platform.getId());
                run.setDirectionId(condition.getDirectionId());
                run.setSearchConditionId(condition.getId());
                run.setStatus(TaskStatus.PENDING.name());
                run.setPageCount(0);
                run.setFetchedCount(0);
                run.setSavedCount(0);
                run.setFailureType("");
                run.setManualActionHint("");
                run.setCreatedAt(now);
                run.setUpdatedAt(now);
                runs.add(run);
            }
        }
        return runs;
    }

    private void executeRunnableRuns(CollectionTaskEntity task, int targetLimit) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(TaskStatus.RUNNING.name());
        if (task.getStartedAt() == null) {
            task.setStartedAt(now);
        }
        task.setUpdatedAt(now);
        collectionTaskRepository.updateTask(task);

        List<CollectionTaskRunEntity> runs = collectionTaskRepository.listRunsByTaskId(task.getId());
        Map<Long, JobPlatformEntity> platformMap = platformRepository.mapById();
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();
        Map<Long, SearchConditionEntity> conditionMap = mapById(searchConditionRepository.list(null, null));
        for (CollectionTaskRunEntity run : runs) {
            TaskStatus status = parseTaskStatus(run.getStatus());
            if (status == TaskStatus.SUCCESS || status == TaskStatus.CANCELED) {
                continue;
            }
            executeOneRun(task, run, targetLimit, platformMap, directionMap, conditionMap);
        }
        refreshTaskAggregate(task.getId());
    }

    private void executeOneRun(CollectionTaskEntity task,
                               CollectionTaskRunEntity run,
                               int targetLimit,
                               Map<Long, JobPlatformEntity> platformMap,
                               Map<Long, JobDirectionEntity> directionMap,
                               Map<Long, SearchConditionEntity> conditionMap) {
        LocalDateTime now = LocalDateTime.now();
        markRunRunning(run, now);
        JobPlatformEntity platform = platformMap.get(run.getPlatformId());
        JobDirectionEntity direction = directionMap.get(run.getDirectionId());
        SearchConditionEntity condition = conditionMap.get(run.getSearchConditionId());
        CollectionResult result = collectOneRun(task, run, targetLimit, platform, direction, condition);
        applyCollectionResult(task, run, result, LocalDateTime.now());
    }

    private void markRunRunning(CollectionTaskRunEntity run, LocalDateTime now) {
        if (run.getStartedAt() == null) {
            run.setStartedAt(now);
        }
        run.setStatus(TaskStatus.RUNNING.name());
        run.setUpdatedAt(now);
        collectionTaskRepository.updateRun(run);
    }

    private CollectionResult collectOneRun(CollectionTaskEntity task,
                                          CollectionTaskRunEntity run,
                                          int targetLimit,
                                          JobPlatformEntity platform,
                                          JobDirectionEntity direction,
                                          SearchConditionEntity condition) {
        if (platform == null || direction == null || condition == null) {
            return CollectionResult.failed(FailureType.UNKNOWN, "采集任务明细缺少平台、方向或搜索条件");
        }
        JobPlatformCollector collector = collectorRegistry.get(platform.getCode());
        if (collector == null) {
            return CollectionResult.failed(FailureType.UNKNOWN, "未找到平台采集器: " + platform.getCode());
        }
        return collector.collect(CollectionContext.builder()
                .taskId(task.getId())
                .taskRunId(run.getId())
                .platformCode(platform.getCode())
                .directionCode(direction.getCode())
                .keyword(condition.getKeyword())
                .cityScope(condition.getCityScope())
                .cityName(condition.getCityName())
                .experience(condition.getExperience())
                .salaryRange(condition.getSalaryRange())
                .targetLimit(targetLimit)
                .build());
    }

    private void applyCollectionResult(CollectionTaskEntity task,
                                       CollectionTaskRunEntity run,
                                       CollectionResult result,
                                       LocalDateTime now) {
        CollectionResult safeResult = result == null
                ? CollectionResult.failed(FailureType.UNKNOWN, "平台采集器返回空结果")
                : result;
        TaskStatus resultStatus = safeResult.getStatus() == null ? TaskStatus.FAILED : safeResult.getStatus();
        int savedCount = 0;
        FailureType failureType = safeResult.getFailureType();
        String failureMessage = safeResult.getFailureMessage();
        String manualActionHint = StringUtils.hasText(safeResult.getManualActionHint()) ? safeResult.getManualActionHint() : "";
        if (resultStatus == TaskStatus.SUCCESS || resultStatus == TaskStatus.PARTIAL_SUCCESS) {
            try {
                savedCount = collectedJobPersistenceService.saveCollectedJobs(
                        run.getPlatformId(),
                        run.getDirectionId(),
                        run.getId(),
                        task.getTaskDate(),
                        safeResult.getItems());
            } catch (RuntimeException exception) {
                resultStatus = TaskStatus.FAILED;
                failureType = FailureType.UNKNOWN;
                failureMessage = "保存采集岗位失败: " + exception.getMessage();
                manualActionHint = "";
            }
        }
        run.setStatus(resultStatus.name());
        run.setPageCount(CollectionRunMetricSanitizer.nonNegativeCount(safeResult.getPageCount()));
        run.setFetchedCount(CollectionRunMetricSanitizer.nonNegativeCount(safeResult.getFetchedCount()));
        run.setSavedCount(savedCount);
        run.setFailureType(failureType == null ? "" : failureType.name());
        run.setFailureMessage(failureMessage);
        run.setManualActionHint(manualActionHint);
        if (resultStatus == TaskStatus.SUCCESS
                || resultStatus == TaskStatus.PARTIAL_SUCCESS
                || resultStatus == TaskStatus.FAILED
                || resultStatus == TaskStatus.WAITING_MANUAL) {
            run.setFinishedAt(now);
        }
        run.setUpdatedAt(now);
        collectionTaskRepository.updateRun(run);
    }

    private void refreshTaskAggregate(Long taskId) {
        CollectionTaskEntity task = requireTask(taskId);
        List<CollectionTaskRunEntity> runs = collectionTaskRepository.listRunsByTaskId(taskId);
        LocalDateTime now = LocalDateTime.now();
        TaskStatus aggregateStatus = CollectionTaskStatusAggregator.aggregate(runs.stream()
                .map(CollectionTaskRunEntity::getStatus)
                .map(this::parseTaskStatus)
                .toList());
        task.setStatus(aggregateStatus.name());
        task.setTotalFetched(sum(runs, CollectionTaskRunEntity::getFetchedCount));
        task.setTotalSaved(sum(runs, CollectionTaskRunEntity::getSavedCount));
        task.setFailureMessage(aggregateFailureMessage(runs));
        task.setFinishedAt(CollectionTaskStatusAggregator.isTerminal(aggregateStatus) ? now : null);
        task.setUpdatedAt(now);
        collectionTaskRepository.updateTask(task);
    }

    private Integer sum(List<CollectionTaskRunEntity> runs, Function<CollectionTaskRunEntity, Integer> countGetter) {
        return runs.stream()
                .map(countGetter)
                .mapToInt(CollectionRunMetricSanitizer::nonNegativeCount)
                .sum();
    }

    private String aggregateFailureMessage(List<CollectionTaskRunEntity> runs) {
        String message = runs.stream()
                .map(CollectionTaskRunEntity::getFailureMessage)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.joining("; "));
        return StringUtils.hasText(message) ? message : null;
    }

    private void validatePageRequest(CollectionTaskQueryRequest request) {
        if (normalizedPageNo(request) < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "pageNo 必须大于等于 1");
        }
        if (normalizedPageSize(request) < 1 || normalizedPageSize(request) > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "pageSize 必须在 1 到 100 之间");
        }
        if (request.getStartDate() != null
                && request.getEndDate() != null
                && request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 不能晚于 endDate");
        }
    }

    private Integer normalizedPageNo(CollectionTaskQueryRequest request) {
        return request.getPageNo() == null ? DEFAULT_PAGE_NO : request.getPageNo();
    }

    private Integer normalizedPageSize(CollectionTaskQueryRequest request) {
        return request.getPageSize() == null ? DEFAULT_PAGE_SIZE : request.getPageSize();
    }

    private CollectionTaskEntity requireTask(Long id) {
        CollectionTaskEntity task = collectionTaskRepository.getTask(id);
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "采集任务不存在");
        }
        return task;
    }

    private CollectionTaskDetailResponse toDetailResponse(CollectionTaskEntity task, List<CollectionTaskRunEntity> runs) {
        Map<Long, JobPlatformEntity> platformMap = platformRepository.mapById();
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();
        Map<Long, SearchConditionEntity> conditionMap = mapById(searchConditionRepository.list(null, null));
        return CollectionTaskDetailResponse.builder()
                .id(task.getId())
                .taskNo(valueOrEmpty(task.getTaskNo()))
                .triggerType(parseTriggerType(task.getTriggerType()))
                .taskDate(task.getTaskDate())
                .status(parseTaskStatus(task.getStatus()))
                .startedAt(task.getStartedAt())
                .finishedAt(task.getFinishedAt())
                .totalFetched(CollectionRunMetricSanitizer.nonNegativeCount(task.getTotalFetched()))
                .totalSaved(CollectionRunMetricSanitizer.nonNegativeCount(task.getTotalSaved()))
                .failureMessage(task.getFailureMessage())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .runs(runs.stream()
                        .map(run -> toRunResponse(run, platformMap, directionMap, conditionMap))
                        .toList())
                .build();
    }

    private CollectionTaskSummaryResponse toSummaryResponse(CollectionTaskEntity task) {
        return CollectionTaskSummaryResponse.builder()
                .id(task.getId())
                .taskNo(valueOrEmpty(task.getTaskNo()))
                .triggerType(parseTriggerType(task.getTriggerType()))
                .taskDate(task.getTaskDate())
                .status(parseTaskStatus(task.getStatus()))
                .startedAt(task.getStartedAt())
                .finishedAt(task.getFinishedAt())
                .totalFetched(CollectionRunMetricSanitizer.nonNegativeCount(task.getTotalFetched()))
                .totalSaved(CollectionRunMetricSanitizer.nonNegativeCount(task.getTotalSaved()))
                .failureMessage(task.getFailureMessage())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    private CollectionTaskRunResponse toRunResponse(CollectionTaskRunEntity run,
                                                    Map<Long, JobPlatformEntity> platformMap,
                                                    Map<Long, JobDirectionEntity> directionMap,
                                                    Map<Long, SearchConditionEntity> conditionMap) {
        JobPlatformEntity platform = platformMap.get(run.getPlatformId());
        JobDirectionEntity direction = directionMap.get(run.getDirectionId());
        SearchConditionEntity condition = conditionMap.get(run.getSearchConditionId());
        return CollectionTaskRunResponse.builder()
                .id(run.getId())
                .platformId(run.getPlatformId())
                .platformName(platform == null ? "" : valueOrEmpty(platform.getName()))
                .directionId(run.getDirectionId())
                .directionName(direction == null ? "" : valueOrEmpty(direction.getName()))
                .searchConditionId(run.getSearchConditionId())
                .keyword(condition == null ? "" : valueOrEmpty(condition.getKeyword()))
                .status(parseTaskStatus(run.getStatus()))
                .pageCount(CollectionRunMetricSanitizer.nonNegativeCount(run.getPageCount()))
                .fetchedCount(CollectionRunMetricSanitizer.nonNegativeCount(run.getFetchedCount()))
                .savedCount(CollectionRunMetricSanitizer.nonNegativeCount(run.getSavedCount()))
                .failureType(StringUtils.hasText(run.getFailureType()) ? run.getFailureType() : null)
                .failureMessage(run.getFailureMessage())
                .manualActionHint(valueOrEmpty(run.getManualActionHint()))
                .startedAt(run.getStartedAt())
                .finishedAt(run.getFinishedAt())
                .build();
    }

    private Map<Long, SearchConditionEntity> mapById(Collection<SearchConditionEntity> conditions) {
        if (conditions == null || conditions.isEmpty()) {
            return Map.of();
        }
        return conditions.stream()
                .filter(condition -> condition.getId() != null)
                .collect(Collectors.toMap(SearchConditionEntity::getId, Function.identity(), (left, right) -> left));
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private TaskStatus parseTaskStatus(String status) {
        return TaskStatusSanitizer.failedWhenInvalid(status);
    }

    private TriggerType parseTriggerType(String triggerType) {
        return TriggerTypeSanitizer.manualWhenInvalid(triggerType);
    }

    private String generateTaskNo(LocalDateTime now) {
        return "CT" + now.format(TASK_NO_TIME_FORMATTER)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    /**
     * Filesystem status for the configured local browser profile directory.
     *
     * @param configured whether the path is non-blank
     * @param exists whether the path exists
     * @param readable whether the current process can read the path
     */
    private record BrowserDirectoryStatus(boolean configured, boolean exists, boolean readable) {
    }

    /**
     * Static diagnosis result for the configured BOSS external worker command.
     *
     * @param available whether the backend can confirm the command has no obvious local entry problem
     * @param message human-readable check result
     */
    private record CommandAvailabilityStatus(boolean available, String message) {
    }

    /**
     * Filesystem status for one path.
     *
     * @param exists whether the path exists
     * @param readable whether the current process can read the path
     */
    private record PathStatus(boolean exists, boolean readable) {
    }

    /**
     * Local worker script path diagnosis.
     *
     * @param checked whether a local script path was found in the command
     * @param missing whether that path is missing or unreadable
     * @param displayPath command token shown to the user
     */
    private record PathCheck(boolean checked, boolean missing, String displayPath) {
    }
}
