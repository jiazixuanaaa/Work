package com.example.boss.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.collector.JobPlatformCollector;
import com.example.boss.collector.JobPlatformCollectorRegistry;
import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectedJobItem;
import com.example.boss.domain.CollectionResult;
import com.example.boss.dto.CollectionReadinessResponse;
import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.dto.CollectionTaskQueryRequest;
import com.example.boss.dto.CollectionTaskRunResponse;
import com.example.boss.dto.CollectionTaskSummaryResponse;
import com.example.boss.dto.CreateCollectionTaskRequest;
import com.example.boss.dto.PageResponse;
import com.example.boss.dto.QuickStartCollectionRequest;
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
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for collection task service boundary behavior.
 */
class CollectionTaskServiceImplTests {

    private final CollectionTaskRepository collectionTaskRepository = mock(CollectionTaskRepository.class);

    private final PlatformRepository platformRepository = mock(PlatformRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final SearchConditionRepository searchConditionRepository = mock(SearchConditionRepository.class);

    private final JobPlatformCollectorRegistry collectorRegistry = mock(JobPlatformCollectorRegistry.class);

    private final CollectedJobPersistenceService collectedJobPersistenceService = mock(CollectedJobPersistenceService.class);

    private final CollectorProperties collectorProperties = new CollectorProperties();

    private final CollectionTaskServiceImpl service = new CollectionTaskServiceImpl(
            collectionTaskRepository,
            platformRepository,
            directionRepository,
            searchConditionRepository,
            collectorRegistry,
            collectedJobPersistenceService,
            collectorProperties);

    /**
     * Registers the platform collectors used by the standard readiness fixtures.
     */
    @BeforeEach
    void setUpRegisteredCollectors() {
        JobPlatformCollector collector = mock(JobPlatformCollector.class);
        when(collectorRegistry.get("boss")).thenReturn(collector);
        when(collectorRegistry.get("zhaopin")).thenReturn(collector);
    }

    /**
     * Verifies task creation fails before inserting a task when no enabled platforms exist.
     */
    @Test
    void createRejectsWhenNoEnabledPlatformExists() {
        when(platformRepository.listAll()).thenReturn(List.of(disabledPlatform()));

        assertThatThrownBy(() -> service.create(emptySelectionRequest()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("没有启用的招聘平台");
                });
        verify(collectionTaskRepository, never()).insertTask(any());
    }

    /**
     * Verifies task creation fails before inserting a task when no enabled directions exist.
     */
    @Test
    void createRejectsWhenNoEnabledDirectionExists() {
        when(platformRepository.listAll()).thenReturn(List.of(enabledPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(disabledDirection()));

        assertThatThrownBy(() -> service.create(emptySelectionRequest()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("没有启用的岗位方向");
                });
        verify(collectionTaskRepository, never()).insertTask(any());
    }

    /**
     * Verifies readiness summarizes enabled collection scope and browser configuration blockers.
     */
    @Test
    void readinessReportsFullScopeAndConfigurationBlockers() {
        JobPlatformEntity platform = namedPlatform();
        JobDirectionEntity direction = namedDirection();
        when(platformRepository.listAll()).thenReturn(List.of(platform));
        when(directionRepository.listAll()).thenReturn(List.of(direction));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanCreateTask()).isTrue();
        assertThat(response.getCanStartTask()).isFalse();
        assertThat(response.getReadyForRealCollection()).isFalse();
        assertThat(response.getEnabledPlatformCount()).isEqualTo(1);
        assertThat(response.getEnabledDirectionCount()).isEqualTo(1);
        assertThat(response.getEnabledSearchConditionCount()).isEqualTo(1);
        assertThat(response.getPlannedRunCount()).isEqualTo(1);
        assertThat(response.getPlatformReadiness()).singleElement().satisfies(status -> {
            assertThat(status.getCollectionMode()).isEqualTo(CollectionMode.AUTHORIZED_BROWSER);
            assertThat(status.getReady()).isFalse();
            assertThat(status.getStatusMessage()).contains("真实页面采集未开启");
        });
        assertThat(response.getBlockingReasons())
                .anySatisfy(reason -> assertThat(reason).contains("真实页面采集未开启"));
    }

    /**
     * Verifies readiness blocks BOSS worker collection when the worker is enabled without a command.
     */
    @Test
    void readinessBlocksBossWorkerWhenCommandIsMissing() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setUserDataDir(".");
        collectorProperties.setBossExternalEnabled(true);
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanStartTask()).isFalse();
        assertThat(response.getReadyForRealCollection()).isFalse();
        assertThat(response.getBossExternalCollectorCommandConfigured()).isFalse();
        assertThat(response.getBossExternalCollectorCommandAvailable()).isFalse();
        assertThat(response.getBossExternalCollectorCommandCheckMessage()).contains("未配置");
        assertThat(response.getBlockingReasons()).anySatisfy(reason -> assertThat(reason).contains("命令未配置"));
    }

    /**
     * Verifies readiness reports an unavailable BOSS worker command when its local script path is missing.
     */
    @Test
    void readinessBlocksBossWorkerWhenLocalScriptIsMissing() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setUserDataDir(".");
        collectorProperties.setBossExternalEnabled(true);
        collectorProperties.setBossExternalCommand(quoted(javaExecutable()) + " tools\\boss-worker\\missing_worker.py");
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanStartTask()).isFalse();
        assertThat(response.getReadyForRealCollection()).isFalse();
        assertThat(response.getBossExternalCollectorCommandConfigured()).isTrue();
        assertThat(response.getBossExternalCollectorCommandAvailable()).isFalse();
        assertThat(response.getBossExternalCollectorCommandCheckMessage()).contains("missing_worker.py");
        assertThat(response.getBlockingReasons()).anySatisfy(reason -> assertThat(reason).contains("missing_worker.py"));
    }

    /**
     * Verifies readiness confirms the repository wrapper script when the configured path exists.
     */
    @Test
    void readinessReportsBossWorkerCommandAvailableWhenWrapperScriptExists() {
        collectorProperties.setBossExternalEnabled(true);
        collectorProperties.setBossExternalCommand(quoted(javaExecutable()) + " tools\\boss-worker\\boss_worker.py");
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanStartTask()).isTrue();
        assertThat(response.getCanCreateTask()).isTrue();
        assertThat(response.getReadyForRealCollection()).isTrue();
        assertThat(response.getRealCollectionEnabled()).isFalse();
        assertThat(response.getBossExternalCollectorCommandConfigured()).isTrue();
        assertThat(response.getBossExternalCollectorCommandAvailable()).isTrue();
        assertThat(response.getBossExternalCollectorCommandCheckMessage()).contains("boss_worker.py");
        assertThat(response.getPlatformReadiness()).singleElement().satisfies(status -> {
            assertThat(status.getCollectionMode()).isEqualTo(CollectionMode.EXTERNAL_WORKER);
            assertThat(status.getReady()).isTrue();
        });
    }

    /**
     * Verifies a browser-backed platform still requires browser configuration when BOSS uses a worker.
     */
    @Test
    void readinessReportsEachPlatformCollectionModeIndependently() {
        collectorProperties.setBossExternalEnabled(true);
        collectorProperties.setBossExternalCommand(quoted(javaExecutable()) + " tools\\boss-worker\\boss_worker.py");
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform(), namedZhaopinPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanCreateTask()).isTrue();
        assertThat(response.getCanStartTask()).isFalse();
        assertThat(response.getPlatformReadiness()).hasSize(2);
        assertThat(response.getPlatformReadiness()).anySatisfy(status -> {
            assertThat(status.getPlatformCode()).isEqualTo("boss");
            assertThat(status.getCollectionMode()).isEqualTo(CollectionMode.EXTERNAL_WORKER);
            assertThat(status.getReady()).isTrue();
        });
        assertThat(response.getPlatformReadiness()).anySatisfy(status -> {
            assertThat(status.getPlatformCode()).isEqualTo("zhaopin");
            assertThat(status.getCollectionMode()).isEqualTo(CollectionMode.AUTHORIZED_BROWSER);
            assertThat(status.getReady()).isFalse();
        });
    }

    /**
     * Verifies an enabled platform without a registered collector fails its static readiness check.
     */
    @Test
    void readinessBlocksEnabledPlatformWithoutRegisteredCollector() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setUserDataDir(".");
        when(platformRepository.listAll()).thenReturn(List.of(namedUnknownPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanCreateTask()).isTrue();
        assertThat(response.getCanStartTask()).isFalse();
        assertThat(response.getReadyForRealCollection()).isFalse();
        assertThat(response.getPlatformReadiness()).singleElement().satisfies(status -> {
            assertThat(status.getPlatformCode()).isEqualTo("unknown");
            assertThat(status.getReady()).isFalse();
            assertThat(status.getStatusMessage()).contains("未注册平台采集器").contains("unknown");
            assertThat(status.getNextAction()).contains("JobPlatformCollector").contains("停用该平台");
        });
        assertThat(response.getBlockingReasons())
                .anySatisfy(reason -> assertThat(reason).contains("未注册平台采集器").contains("unknown"));
    }

    /**
     * Verifies quick-start reuses readiness and rejects an unregistered platform before persistence.
     */
    @Test
    void quickStartRejectsEnabledPlatformWithoutRegisteredCollector() {
        collectorProperties.setRealEnabled(true);
        collectorProperties.setUserDataDir(".");
        when(platformRepository.listAll()).thenReturn(List.of(namedUnknownPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        assertThatThrownBy(() -> service.quickStart(QuickStartCollectionRequest.builder().build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("一键采集未就绪");
                    assertThat(exception.getMessage()).contains("未注册平台采集器").contains("unknown");
                });
        verify(collectionTaskRepository, never()).insertTask(any());
    }

    /**
     * Verifies one-click collection does not create a misleading task before all platforms are ready.
     */
    @Test
    void quickStartRejectsBeforePersistingWhenRealCollectionIsNotReady() {
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));

        assertThatThrownBy(() -> service.quickStart(QuickStartCollectionRequest.builder().build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("一键采集未就绪");
                    assertThat(exception.getMessage()).contains("真实页面采集未开启");
                });
        verify(collectionTaskRepository, never()).insertTask(any());
    }

    /**
     * Verifies one-click scope ignores conditions that belong to disabled directions.
     */
    @Test
    void readinessExcludesSearchConditionsOutsideEnabledDirections() {
        SearchConditionEntity historicalCondition = searchCondition();
        historicalCondition.setDirectionId(99L);
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(historicalCondition));

        CollectionReadinessResponse response = service.readiness();

        assertThat(response.getCanCreateTask()).isFalse();
        assertThat(response.getEnabledSearchConditionCount()).isZero();
        assertThat(response.getBlockingReasons())
                .anySatisfy(reason -> assertThat(reason).contains("没有启用的搜索条件"));
    }

    /**
     * Verifies jobs returned before a platform block are persisted and exposed as partial success.
     */
    @Test
    void createPersistsPartialSuccessItems() {
        AtomicReference<CollectionTaskEntity> storedTask = new AtomicReference<>();
        AtomicReference<List<CollectionTaskRunEntity>> storedRuns = new AtomicReference<>(List.of());
        doAnswer(invocation -> {
            CollectionTaskEntity task = invocation.getArgument(0);
            task.setId(1L);
            storedTask.set(task);
            return null;
        }).when(collectionTaskRepository).insertTask(any(CollectionTaskEntity.class));
        doAnswer(invocation -> {
            List<CollectionTaskRunEntity> runs = invocation.getArgument(0);
            runs.get(0).setId(10L);
            storedRuns.set(runs);
            return null;
        }).when(collectionTaskRepository).insertRuns(anyList());
        when(collectionTaskRepository.getTask(1L)).thenAnswer(invocation -> storedTask.get());
        when(collectionTaskRepository.listRunsByTaskId(1L)).thenAnswer(invocation -> storedRuns.get());
        when(platformRepository.listAll()).thenReturn(List.of(namedPlatform()));
        when(platformRepository.mapById()).thenReturn(Map.of(1L, namedPlatform()));
        when(directionRepository.listAll()).thenReturn(List.of(namedDirection()));
        when(directionRepository.mapById()).thenReturn(Map.of(2L, namedDirection()));
        when(searchConditionRepository.list(null, true)).thenReturn(List.of(searchCondition()));
        when(searchConditionRepository.list(null, null)).thenReturn(List.of(searchCondition()));
        JobPlatformCollector collector = mock(JobPlatformCollector.class);
        CollectedJobItem item = CollectedJobItem.builder()
                .platformJobId("partial-1")
                .title("Java Engineer")
                .build();
        when(collectorRegistry.get("boss")).thenReturn(collector);
        when(collector.collect(any())).thenReturn(CollectionResult.partialSuccess(
                2,
                List.of(item),
                FailureType.CAPTCHA_REQUIRED,
                "第二页需要验证码",
                "完成验证码后重试"));
        when(collectedJobPersistenceService.saveCollectedJobs(
                eq(1L), eq(2L), eq(10L), any(LocalDate.class), anyList())).thenReturn(1);

        CollectionTaskDetailResponse response = service.create(emptySelectionRequest());

        assertThat(response.getStatus()).isEqualTo(TaskStatus.PARTIAL_SUCCESS);
        assertThat(response.getTotalFetched()).isEqualTo(1);
        assertThat(response.getTotalSaved()).isEqualTo(1);
        assertThat(response.getRuns()).singleElement().satisfies(run -> {
            assertThat(run.getStatus()).isEqualTo(TaskStatus.PARTIAL_SUCCESS);
            assertThat(run.getFetchedCount()).isEqualTo(1);
            assertThat(run.getSavedCount()).isEqualTo(1);
            assertThat(run.getFailureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED.name());
        });
        verify(collectedJobPersistenceService).saveCollectedJobs(
                eq(1L), eq(2L), eq(10L), any(LocalDate.class), eq(List.of(item)));
    }

    /**
     * Verifies task detail response keeps OpenAPI-required contract fields non-null.
     */
    @Test
    void detailSanitizesStoredRequiredContractFields() {
        CollectionTaskEntity task = storedTask();
        task.setTaskNo(null);
        task.setTotalFetched(null);
        task.setTotalSaved(-3);
        CollectionTaskRunEntity run = storedRun();
        run.setPageCount(null);
        run.setFetchedCount(-2);
        run.setSavedCount(null);
        run.setManualActionHint(null);
        JobPlatformEntity platform = namedPlatform();
        platform.setName(null);
        JobDirectionEntity direction = namedDirection();
        direction.setName(null);
        SearchConditionEntity condition = searchCondition();
        condition.setKeyword(null);
        when(collectionTaskRepository.getTask(1L)).thenReturn(task);
        when(collectionTaskRepository.listRunsByTaskId(1L)).thenReturn(List.of(run));
        when(platformRepository.mapById()).thenReturn(Map.of(1L, platform));
        when(directionRepository.mapById()).thenReturn(Map.of(2L, direction));
        when(searchConditionRepository.list(null, null)).thenReturn(List.of(condition));

        CollectionTaskDetailResponse response = service.detail(1L);

        assertThat(response.getTaskNo()).isEmpty();
        assertThat(response.getTotalFetched()).isZero();
        assertThat(response.getTotalSaved()).isZero();
        CollectionTaskRunResponse runResponse = response.getRuns().get(0);
        assertThat(runResponse.getPlatformName()).isEmpty();
        assertThat(runResponse.getDirectionName()).isEmpty();
        assertThat(runResponse.getKeyword()).isEmpty();
        assertThat(runResponse.getPageCount()).isZero();
        assertThat(runResponse.getFetchedCount()).isZero();
        assertThat(runResponse.getSavedCount()).isZero();
        assertThat(runResponse.getManualActionHint()).isEmpty();
    }

    /**
     * Verifies dirty task statuses and condition rows do not break detail responses.
     */
    @Test
    void detailSanitizesInvalidStatusesAndSkipsConditionRowsMissingId() {
        CollectionTaskEntity task = storedTask();
        task.setStatus("BROKEN");
        task.setTriggerType("BROKEN");
        CollectionTaskRunEntity run = storedRun();
        run.setStatus("UNKNOWN");
        SearchConditionEntity condition = searchCondition();
        condition.setId(null);
        when(collectionTaskRepository.getTask(1L)).thenReturn(task);
        when(collectionTaskRepository.listRunsByTaskId(1L)).thenReturn(List.of(run));
        when(platformRepository.mapById()).thenReturn(Map.of());
        when(directionRepository.mapById()).thenReturn(Map.of());
        when(searchConditionRepository.list(null, null)).thenReturn(List.of(condition));

        CollectionTaskDetailResponse response = service.detail(1L);

        assertThat(response.getStatus()).isEqualTo(TaskStatus.FAILED);
        assertThat(response.getTriggerType()).isEqualTo(TriggerType.MANUAL);
        assertThat(response.getRuns()).singleElement().satisfies(runResponse -> {
            assertThat(runResponse.getStatus()).isEqualTo(TaskStatus.FAILED);
            assertThat(runResponse.getKeyword()).isEmpty();
        });
    }

    /**
     * Verifies task page response keeps OpenAPI-required summary fields non-null.
     */
    @Test
    void pageSanitizesStoredRequiredSummaryFields() {
        CollectionTaskEntity task = storedTask();
        task.setTaskNo(null);
        task.setTotalFetched(null);
        task.setTotalSaved(-1);
        Page<CollectionTaskEntity> taskPage = Page.of(1, 20, 1);
        taskPage.setRecords(List.of(task));
        when(collectionTaskRepository.pageTasks(1, 20, null, null, null)).thenReturn(taskPage);

        PageResponse<CollectionTaskSummaryResponse> response = service.page(CollectionTaskQueryRequest.builder().build());

        assertThat(response.getRecords()).singleElement().satisfies(summary -> {
            assertThat(summary.getTaskNo()).isEmpty();
            assertThat(summary.getStatus()).isEqualTo(TaskStatus.SUCCESS);
            assertThat(summary.getTotalFetched()).isZero();
            assertThat(summary.getTotalSaved()).isZero();
        });
    }

    /**
     * Verifies dirty summary task statuses fall back to a valid public enum value.
     */
    @Test
    void pageSanitizesInvalidStoredStatus() {
        CollectionTaskEntity task = storedTask();
        task.setStatus("BROKEN");
        task.setTriggerType("UNKNOWN");
        Page<CollectionTaskEntity> taskPage = Page.of(1, 20, 1);
        taskPage.setRecords(List.of(task));
        when(collectionTaskRepository.pageTasks(1, 20, null, null, null)).thenReturn(taskPage);

        PageResponse<CollectionTaskSummaryResponse> response = service.page(CollectionTaskQueryRequest.builder().build());

        assertThat(response.getRecords()).singleElement().satisfies(summary -> {
            assertThat(summary.getStatus()).isEqualTo(TaskStatus.FAILED);
            assertThat(summary.getTriggerType()).isEqualTo(TriggerType.MANUAL);
        });
    }

    private CreateCollectionTaskRequest emptySelectionRequest() {
        return CreateCollectionTaskRequest.builder()
                .platformIds(List.of())
                .directionIds(List.of())
                .targetLimit(10)
                .build();
    }

    private JobPlatformEntity enabledPlatform() {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(1L);
        entity.setCode("boss");
        entity.setEnabled(true);
        return entity;
    }

    private JobPlatformEntity disabledPlatform() {
        JobPlatformEntity entity = enabledPlatform();
        entity.setEnabled(false);
        return entity;
    }

    private CollectionTaskEntity storedTask() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 8, 10, 0);
        CollectionTaskEntity entity = new CollectionTaskEntity();
        entity.setId(1L);
        entity.setTaskNo("CT202607081000000001");
        entity.setTriggerType(TriggerType.MANUAL.name());
        entity.setTaskDate(LocalDate.of(2026, 7, 8));
        entity.setStatus(TaskStatus.SUCCESS.name());
        entity.setTotalFetched(1);
        entity.setTotalSaved(1);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    private CollectionTaskRunEntity storedRun() {
        CollectionTaskRunEntity entity = new CollectionTaskRunEntity();
        entity.setId(10L);
        entity.setTaskId(1L);
        entity.setPlatformId(1L);
        entity.setDirectionId(2L);
        entity.setSearchConditionId(3L);
        entity.setStatus(TaskStatus.WAITING_MANUAL.name());
        entity.setFailureType("");
        return entity;
    }

    private JobPlatformEntity namedPlatform() {
        JobPlatformEntity entity = enabledPlatform();
        entity.setName("BOSS直聘");
        return entity;
    }

    private JobPlatformEntity namedZhaopinPlatform() {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(4L);
        entity.setCode("zhaopin");
        entity.setName("智联招聘");
        entity.setEnabled(true);
        return entity;
    }

    private JobPlatformEntity namedUnknownPlatform() {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(9L);
        entity.setCode("unknown");
        entity.setName("未知平台");
        entity.setEnabled(true);
        return entity;
    }

    private JobDirectionEntity namedDirection() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(2L);
        entity.setCode("java_backend");
        entity.setName("Java后端");
        entity.setEnabled(true);
        return entity;
    }

    private SearchConditionEntity searchCondition() {
        SearchConditionEntity entity = new SearchConditionEntity();
        entity.setId(3L);
        entity.setDirectionId(2L);
        entity.setKeyword("Java后端");
        return entity;
    }

    private JobDirectionEntity disabledDirection() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(1L);
        entity.setCode("java_backend");
        entity.setEnabled(false);
        return entity;
    }

    private String javaExecutable() {
        String executableName = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executableName).toString();
    }

    private String quoted(String value) {
        return "\"" + value + "\"";
    }
}
