package com.example.boss.service.impl;

import com.example.boss.client.LlmClient;
import com.example.boss.config.CollectorProperties;
import com.example.boss.config.LlmRuntimeProperties;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.dto.AppSettingsResponse;
import com.example.boss.dto.BrowserProfileOptionResponse;
import com.example.boss.dto.CollectionPlatformOptionResponse;
import com.example.boss.dto.LlmProviderOptionResponse;
import com.example.boss.dto.LlmTestResponse;
import com.example.boss.dto.LlmTestRequest;
import com.example.boss.dto.SettingsOptionsResponse;
import com.example.boss.dto.UpdateAppSettingsRequest;
import com.example.boss.enums.CollectionMode;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.LlmProtocol;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.AppSettingRepository;
import com.example.boss.service.SettingsService;
import com.example.boss.service.BrowserProfileDiscoveryService;
import jakarta.annotation.PostConstruct;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Default settings service that seeds runtime settings from environment defaults and applies admin
 * console changes to live configuration beans so they take effect without a restart.
 */
@Service
@DependsOn("flyway")
public class SettingsServiceImpl implements SettingsService {

    static final String KEY_REAL_ENABLED = "collector.real-enabled";

    static final String KEY_USER_DATA_DIR = "collector.user-data-dir";

    static final String KEY_HEADLESS = "collector.headless";

    static final String KEY_TARGET_LIMIT = "collector.target-limit";

    static final String KEY_PAGE_TIMEOUT_MS = "collector.page-timeout-ms";

    static final String KEY_BOSS_EXTERNAL_ENABLED = "collector.boss-external-enabled";

    static final String KEY_BOSS_EXTERNAL_COMMAND = "collector.boss-external-command";

    static final String KEY_BOSS_EXTERNAL_TIMEOUT_MS = "collector.boss-external-timeout-ms";

    static final String KEY_LLM_PROTOCOL = "llm.protocol";

    static final String KEY_LLM_BASE_URL = "llm.base-url";

    static final String KEY_LLM_MODEL = "llm.model";

    static final String KEY_LLM_API_KEY = "llm.api-key";

    private final AppSettingRepository appSettingRepository;

    private final CollectorProperties collectorProperties;

    private final LlmRuntimeProperties llmRuntimeProperties;

    private final LlmClient llmClient;

    private final BrowserProfileDiscoveryService browserProfileDiscoveryService;

    /**
     * Creates the settings service.
     *
     * @param appSettingRepository app setting repository
     * @param collectorProperties live collector properties bean
     * @param llmRuntimeProperties live LLM runtime properties bean
     * @param llmClient LLM client used for configuration testing
     * @param browserProfileDiscoveryService local browser profile discovery service
     */
    public SettingsServiceImpl(AppSettingRepository appSettingRepository,
                               CollectorProperties collectorProperties,
                               LlmRuntimeProperties llmRuntimeProperties,
                               LlmClient llmClient,
                               BrowserProfileDiscoveryService browserProfileDiscoveryService) {
        this.appSettingRepository = appSettingRepository;
        this.collectorProperties = collectorProperties;
        this.llmRuntimeProperties = llmRuntimeProperties;
        this.llmClient = llmClient;
        this.browserProfileDiscoveryService = browserProfileDiscoveryService;
    }

    /**
     * Loads persisted settings at startup, applying stored values over environment defaults and
     * seeding any key that has never been persisted with the current environment default.
     */
    @PostConstruct
    @Transactional(rollbackFor = Exception.class)
    public void initialize() {
        Map<String, String> stored = appSettingRepository.loadAll();
        applyStored(stored);
        seedMissing(stored);
    }

    @Override
    public AppSettingsResponse current() {
        return buildResponse();
    }

    @Override
    public SettingsOptionsResponse options() {
        List<BrowserProfileOptionResponse> browserProfiles = browserProfileDiscoveryService.discover();
        return SettingsOptionsResponse.builder()
                .llmProviders(llmProviderOptions())
                .browserProfiles(browserProfiles)
                .browserProfileDiscoveryMessage(browserProfiles.isEmpty()
                        ? "未自动检测到可用的 Chrome、Edge 或 Chromium 用户目录，可在高级设置中手动填写"
                        : "已自动检测到 " + browserProfiles.size() + " 个浏览器用户目录，请选择已登录招聘平台的浏览器")
                .collectionPlatformNames(List.of("BOSS直聘", "智联招聘", "前程无忧 51job", "猎聘", "拉勾", "脉脉招聘"))
                .collectionPlatforms(collectionPlatformOptions())
                .bossExternalCollectorCommandExamples(List.of(
                        "python tools\\boss-worker\\boss_worker.py --command-template \"python G:\\tools\\boss-zhipin-scraper\\scripts\\boss_cdp_raw.py --keyword {keyword} --city {city} --pages {pages} --format json\"",
                        "python tools\\boss-worker\\boss_worker.py --command-template \"python G:\\tools\\boss-zhipin-scraper\\scripts\\boss_cdp_raw.py --keyword {keyword} --city {city} --pages {pages} --format json --output-dir {result_dir}\""))
                .bossExternalCollectorOutputContract("stdout 必须输出 JSON；支持 {\"jobs\": [...]} 或岗位数组。岗位项至少包含 title/job_title、company/companyName、url/detailUrl，可选 salary、city、experience、education、description。")
                .build();
    }

    /**
     * Returns structured collection capability metadata for all supported recruiting platforms.
     *
     * @return platform collection options
     */
    private List<CollectionPlatformOptionResponse> collectionPlatformOptions() {
        return List.of(
                collectionPlatformOption(
                        "boss",
                        "BOSS直聘",
                        List.of(CollectionMode.AUTHORIZED_BROWSER, CollectionMode.EXTERNAL_WORKER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        true,
                        "普通用户选择已登录 BOSS 直聘的浏览器即可；外部 worker 仅作为高级采集选项"),
                collectionPlatformOption(
                        "zhaopin",
                        "智联招聘",
                        List.of(CollectionMode.AUTHORIZED_BROWSER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        false,
                        "使用已登录智联招聘的本地浏览器用户数据目录"),
                collectionPlatformOption(
                        "job51",
                        "前程无忧 51job",
                        List.of(CollectionMode.AUTHORIZED_BROWSER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        false,
                        "使用已登录 51job 的本地浏览器用户数据目录"),
                collectionPlatformOption(
                        "liepin",
                        "猎聘",
                        List.of(CollectionMode.AUTHORIZED_BROWSER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        false,
                        "使用已登录猎聘的本地浏览器用户数据目录"),
                collectionPlatformOption(
                        "lagou",
                        "拉勾",
                        List.of(CollectionMode.AUTHORIZED_BROWSER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        false,
                        "使用已登录拉勾的本地浏览器用户数据目录"),
                collectionPlatformOption(
                        "maimai",
                        "脉脉招聘",
                        List.of(CollectionMode.AUTHORIZED_BROWSER),
                        CollectionMode.AUTHORIZED_BROWSER,
                        false,
                        "使用已登录脉脉招聘的本地浏览器用户数据目录"));
    }

    /**
     * Builds one platform collection option.
     *
     * @param code stable platform code
     * @param name platform display name
     * @param supportedModes supported runtime modes
     * @param recommendedMode recommended mode for normal users
     * @param externalWorkerAvailable whether an external worker adapter exists
     * @param setupSummary user-facing setup summary
     * @return platform option response
     */
    private CollectionPlatformOptionResponse collectionPlatformOption(
            String code,
            String name,
            List<CollectionMode> supportedModes,
            CollectionMode recommendedMode,
            boolean externalWorkerAvailable,
            String setupSummary) {
        return CollectionPlatformOptionResponse.builder()
                .code(code)
                .name(name)
                .supportedModes(supportedModes)
                .recommendedMode(recommendedMode)
                .requiresAuthorizedBrowser(recommendedMode == CollectionMode.AUTHORIZED_BROWSER)
                .externalWorkerAvailable(externalWorkerAvailable)
                .setupSummary(setupSummary)
                .build();
    }

    @Override
    public LlmTestResponse testLlm(LlmTestRequest request) {
        LlmCallConfiguration configuration = currentLlmCallConfiguration();
        try {
            configuration = draftLlmCallConfiguration(request);
            SkillExtractionResult result = llmClient.extractSkills(LlmSkillExtractionInput.builder()
                    .snapshotId(0L)
                    .title("Java Backend Engineer")
                    .companyName("Configuration Test")
                    .city("Shanghai")
                    .salaryText("20-30K")
                    .directionName("Java后端")
                    .rawDescription("岗位要求熟悉 Java、Spring Boot、MySQL、Redis 和微服务架构。")
                    .build(), configuration);
            int skillCount = result.getSkills() == null ? 0 : result.getSkills().size();
            return LlmTestResponse.builder()
                    .success(true)
                    .message("LLM 配置可用，已成功返回结构化技能")
                    .provider(protocol(configuration).providerCode())
                    .model(nullToEmpty(configuration.getModel()))
                    .extractedSkillCount(skillCount)
                    .build();
        } catch (RuntimeException exception) {
            return LlmTestResponse.builder()
                    .success(false)
                    .message(exception.getMessage())
                    .provider(protocol(configuration).providerCode())
                    .model(nullToEmpty(configuration.getModel()))
                    .extractedSkillCount(0)
                    .build();
        }
    }

    /**
     * Builds an isolated test configuration from optional draft fields and active runtime defaults.
     *
     * @param request optional draft settings
     * @return validated call configuration that is never persisted
     */
    private LlmCallConfiguration draftLlmCallConfiguration(LlmTestRequest request) {
        if (request == null) {
            return currentLlmCallConfiguration();
        }
        LlmProtocol effectiveProtocol = request.getLlmProtocol() == null
                ? protocol()
                : parseRequestedProtocol(request.getLlmProtocol());
        String effectiveBaseUrl = request.getLlmBaseUrl() == null
                ? llmRuntimeProperties.getBaseUrl()
                : request.getLlmBaseUrl().trim();
        String effectiveModel = request.getLlmModel() == null
                ? llmRuntimeProperties.getModel()
                : request.getLlmModel().trim();
        String effectiveApiKey = draftLlmApiKey(request, effectiveProtocol, effectiveBaseUrl);
        if (!StringUtils.hasText(effectiveBaseUrl)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "LLM Base URL 不能为空");
        }
        validateLlmBaseUrl(effectiveBaseUrl);
        if (!StringUtils.hasText(effectiveModel)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "LLM 模型名称不能为空");
        }
        if (effectiveProtocol.requiresApiKey() && !StringUtils.hasText(effectiveApiKey)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED,
                    "测试新的 LLM 服务地址时必须填写该服务的 API Key");
        }
        return LlmCallConfiguration.builder()
                .protocol(effectiveProtocol)
                .baseUrl(effectiveBaseUrl)
                .apiKey(effectiveApiKey)
                .model(effectiveModel)
                .build();
    }

    /**
     * Resolves a draft test key without leaking one provider's saved key to another endpoint.
     *
     * @param request draft request
     * @param effectiveProtocol draft protocol
     * @param effectiveBaseUrl draft base URL
     * @return explicitly supplied key, safely reusable saved key, or an empty string
     */
    private String draftLlmApiKey(LlmTestRequest request,
                                  LlmProtocol effectiveProtocol,
                                  String effectiveBaseUrl) {
        if (StringUtils.hasText(request.getLlmApiKey())) {
            return request.getLlmApiKey().trim();
        }
        if (effectiveProtocol == LlmProtocol.OLLAMA) {
            return "";
        }
        boolean sameSavedEndpoint = effectiveProtocol == protocol()
                && normalizeBaseUrl(effectiveBaseUrl).equals(normalizeBaseUrl(llmRuntimeProperties.getBaseUrl()));
        return sameSavedEndpoint ? nullToEmpty(llmRuntimeProperties.getApiKey()) : "";
    }

    /**
     * Snapshots active mutable LLM properties for one isolated test call.
     *
     * @return active call configuration snapshot
     */
    private LlmCallConfiguration currentLlmCallConfiguration() {
        return LlmCallConfiguration.builder()
                .protocol(protocol())
                .baseUrl(llmRuntimeProperties.getBaseUrl())
                .apiKey(llmRuntimeProperties.getApiKey())
                .model(llmRuntimeProperties.getModel())
                .build();
    }

    /**
     * Returns a normalized endpoint value for safe saved-key reuse comparison.
     *
     * @param value endpoint value
     * @return trimmed endpoint without trailing slashes
     */
    private String normalizeBaseUrl(String value) {
        String normalized = nullToEmpty(value).trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    /**
     * Resolves a protocol from an isolated configuration with the standard default.
     *
     * @param configuration isolated LLM configuration
     * @return effective protocol
     */
    private LlmProtocol protocol(LlmCallConfiguration configuration) {
        return configuration == null || configuration.getProtocol() == null
                ? LlmProtocol.OPENAI_COMPATIBLE
                : configuration.getProtocol();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppSettingsResponse update(UpdateAppSettingsRequest request) {
        validateEffectiveSettings(request);
        Map<String, String> changes = new LinkedHashMap<>();
        if (request.getCollectorRealEnabled() != null) {
            collectorProperties.setRealEnabled(request.getCollectorRealEnabled());
            changes.put(KEY_REAL_ENABLED, Boolean.toString(request.getCollectorRealEnabled()));
        }
        if (request.getCollectorUserDataDir() != null) {
            collectorProperties.setUserDataDir(request.getCollectorUserDataDir().trim());
            changes.put(KEY_USER_DATA_DIR, request.getCollectorUserDataDir().trim());
        }
        if (request.getCollectorHeadless() != null) {
            collectorProperties.setHeadless(request.getCollectorHeadless());
            changes.put(KEY_HEADLESS, Boolean.toString(request.getCollectorHeadless()));
        }
        if (request.getCollectorTargetLimit() != null) {
            collectorProperties.setTargetLimit(request.getCollectorTargetLimit());
            changes.put(KEY_TARGET_LIMIT, Integer.toString(request.getCollectorTargetLimit()));
        }
        if (request.getCollectorPageTimeoutMs() != null) {
            collectorProperties.setPageTimeoutMs(request.getCollectorPageTimeoutMs());
            changes.put(KEY_PAGE_TIMEOUT_MS, Integer.toString(request.getCollectorPageTimeoutMs()));
        }
        if (request.getBossExternalCollectorEnabled() != null) {
            collectorProperties.setBossExternalEnabled(request.getBossExternalCollectorEnabled());
            changes.put(KEY_BOSS_EXTERNAL_ENABLED, Boolean.toString(request.getBossExternalCollectorEnabled()));
        }
        if (request.getBossExternalCollectorCommand() != null) {
            collectorProperties.setBossExternalCommand(request.getBossExternalCollectorCommand().trim());
            changes.put(KEY_BOSS_EXTERNAL_COMMAND, request.getBossExternalCollectorCommand().trim());
        }
        if (request.getBossExternalCollectorTimeoutMs() != null) {
            collectorProperties.setBossExternalTimeoutMs(request.getBossExternalCollectorTimeoutMs());
            changes.put(KEY_BOSS_EXTERNAL_TIMEOUT_MS, Integer.toString(request.getBossExternalCollectorTimeoutMs()));
        }
        if (request.getLlmProtocol() != null) {
            LlmProtocol protocol = parseRequestedProtocol(request.getLlmProtocol());
            llmRuntimeProperties.setProtocol(protocol);
            changes.put(KEY_LLM_PROTOCOL, protocol.name());
        }
        if (request.getLlmBaseUrl() != null) {
            llmRuntimeProperties.setBaseUrl(request.getLlmBaseUrl().trim());
            changes.put(KEY_LLM_BASE_URL, request.getLlmBaseUrl().trim());
        }
        if (request.getLlmModel() != null) {
            llmRuntimeProperties.setModel(request.getLlmModel().trim());
            changes.put(KEY_LLM_MODEL, request.getLlmModel().trim());
        }
        if (Boolean.TRUE.equals(request.getClearLlmApiKey())) {
            llmRuntimeProperties.setApiKey("");
            changes.put(KEY_LLM_API_KEY, "");
        } else if (StringUtils.hasText(request.getLlmApiKey())) {
            llmRuntimeProperties.setApiKey(request.getLlmApiKey().trim());
            changes.put(KEY_LLM_API_KEY, request.getLlmApiKey().trim());
        }
        if (!changes.isEmpty()) {
            appSettingRepository.upsertAll(changes);
        }
        return buildResponse();
    }

    private void validateEffectiveSettings(UpdateAppSettingsRequest request) {
        boolean effectiveRealEnabled = request.getCollectorRealEnabled() == null
                ? Boolean.TRUE.equals(collectorProperties.getRealEnabled())
                : Boolean.TRUE.equals(request.getCollectorRealEnabled());
        String effectiveUserDataDir = request.getCollectorUserDataDir() == null
                ? collectorProperties.getUserDataDir()
                : request.getCollectorUserDataDir().trim();
        if (collectorSettingsTouched(request)
                && effectiveRealEnabled
                && !StringUtils.hasText(effectiveUserDataDir)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "启用真实平台采集时必须填写浏览器用户数据目录");
        }
        if (collectorSettingsTouched(request) && effectiveRealEnabled) {
            validateBrowserUserDataDir(effectiveUserDataDir);
        }

        boolean effectiveBossExternalEnabled = request.getBossExternalCollectorEnabled() == null
                ? Boolean.TRUE.equals(collectorProperties.getBossExternalEnabled())
                : Boolean.TRUE.equals(request.getBossExternalCollectorEnabled());
        String effectiveBossExternalCommand = request.getBossExternalCollectorCommand() == null
                ? collectorProperties.getBossExternalCommand()
                : request.getBossExternalCollectorCommand().trim();
        if (bossExternalSettingsTouched(request)
                && effectiveBossExternalEnabled
                && !StringUtils.hasText(effectiveBossExternalCommand)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "启用 BOSS 外部采集 worker 时必须填写 worker 命令");
        }

        if (llmEffectiveConfigurationMustBeValid(request)) {
            LlmProtocol effectiveProtocol = request.getLlmProtocol() == null
                    ? protocol()
                    : parseRequestedProtocol(request.getLlmProtocol());
            String effectiveBaseUrl = request.getLlmBaseUrl() == null
                    ? llmRuntimeProperties.getBaseUrl()
                    : request.getLlmBaseUrl().trim();
            String effectiveModel = request.getLlmModel() == null
                    ? llmRuntimeProperties.getModel()
                    : request.getLlmModel().trim();
            String effectiveApiKey = effectiveApiKey(request);
            if (!StringUtils.hasText(effectiveBaseUrl)) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "LLM Base URL 不能为空");
            }
            validateLlmBaseUrl(effectiveBaseUrl);
            if (!StringUtils.hasText(effectiveModel)) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "LLM 模型名称不能为空");
            }
            if (effectiveProtocol.requiresApiKey() && !StringUtils.hasText(effectiveApiKey)) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, effectiveProtocol.providerCode() + " 协议必须配置 LLM API Key");
            }
        }
    }

    private String effectiveApiKey(UpdateAppSettingsRequest request) {
        if (Boolean.TRUE.equals(request.getClearLlmApiKey())) {
            return "";
        }
        if (StringUtils.hasText(request.getLlmApiKey())) {
            return request.getLlmApiKey().trim();
        }
        return llmRuntimeProperties.getApiKey();
    }

    /**
     * Validates that an authorized browser user-data path is an existing readable directory.
     *
     * @param value effective browser user-data directory
     */
    private void validateBrowserUserDataDir(String value) {
        try {
            Path path = Path.of(value.trim());
            if (!Files.isDirectory(path) || !Files.isReadable(path)) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_FAILED,
                        "浏览器用户数据目录不存在、不是目录或不可读，请使用系统自动检测的目录");
            }
        } catch (InvalidPathException | SecurityException exception) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "浏览器用户数据目录格式无效或不可访问");
        }
    }

    private boolean collectorSettingsTouched(UpdateAppSettingsRequest request) {
        return request.getCollectorRealEnabled() != null
                || request.getCollectorUserDataDir() != null;
    }

    private boolean bossExternalSettingsTouched(UpdateAppSettingsRequest request) {
        return request.getBossExternalCollectorEnabled() != null
                || request.getBossExternalCollectorCommand() != null;
    }

    private boolean llmCoreSettingsTouched(UpdateAppSettingsRequest request) {
        return request.getLlmProtocol() != null
                || request.getLlmBaseUrl() != null
                || request.getLlmModel() != null;
    }

    /**
     * Determines whether this partial update can alter the effective LLM call configuration.
     *
     * @param request settings update
     * @return true when the resulting LLM configuration must be revalidated
     */
    private boolean llmEffectiveConfigurationMustBeValid(UpdateAppSettingsRequest request) {
        return llmCoreSettingsTouched(request) || Boolean.TRUE.equals(request.getClearLlmApiKey());
    }

    /**
     * Validates that an LLM endpoint is an absolute HTTP(S) URL.
     *
     * @param value configured base URL
     */
    private void validateLlmBaseUrl(String value) {
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    || !StringUtils.hasText(uri.getHost())) {
                throw new IllegalArgumentException("unsupported LLM URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "LLM Base URL 必须是合法的 http 或 https 地址");
        }
    }

    private LlmProtocol parseRequestedProtocol(String value) {
        LlmProtocol parsed = LlmProtocol.from(value, null);
        if (parsed == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "不支持的 LLM 协议: " + value);
        }
        return parsed;
    }

    private void applyStored(Map<String, String> stored) {
        if (stored.containsKey(KEY_REAL_ENABLED)) {
            collectorProperties.setRealEnabled(parseBoolean(stored.get(KEY_REAL_ENABLED), collectorProperties.getRealEnabled()));
        }
        if (stored.containsKey(KEY_USER_DATA_DIR)) {
            collectorProperties.setUserDataDir(nullToEmpty(stored.get(KEY_USER_DATA_DIR)));
        }
        if (stored.containsKey(KEY_HEADLESS)) {
            collectorProperties.setHeadless(parseBoolean(stored.get(KEY_HEADLESS), collectorProperties.getHeadless()));
        }
        if (stored.containsKey(KEY_TARGET_LIMIT)) {
            collectorProperties.setTargetLimit(parseInteger(stored.get(KEY_TARGET_LIMIT), collectorProperties.getTargetLimit()));
        }
        if (stored.containsKey(KEY_PAGE_TIMEOUT_MS)) {
            collectorProperties.setPageTimeoutMs(parseInteger(stored.get(KEY_PAGE_TIMEOUT_MS), collectorProperties.getPageTimeoutMs()));
        }
        if (stored.containsKey(KEY_BOSS_EXTERNAL_ENABLED)) {
            collectorProperties.setBossExternalEnabled(parseBoolean(stored.get(KEY_BOSS_EXTERNAL_ENABLED), collectorProperties.getBossExternalEnabled()));
        }
        if (stored.containsKey(KEY_BOSS_EXTERNAL_COMMAND)) {
            collectorProperties.setBossExternalCommand(nullToEmpty(stored.get(KEY_BOSS_EXTERNAL_COMMAND)));
        }
        if (stored.containsKey(KEY_BOSS_EXTERNAL_TIMEOUT_MS)) {
            collectorProperties.setBossExternalTimeoutMs(parseInteger(
                    stored.get(KEY_BOSS_EXTERNAL_TIMEOUT_MS),
                    collectorProperties.getBossExternalTimeoutMs()));
        }
        if (stored.containsKey(KEY_LLM_PROTOCOL)) {
            llmRuntimeProperties.setProtocol(LlmProtocol.from(stored.get(KEY_LLM_PROTOCOL), llmRuntimeProperties.getProtocol()));
        }
        if (stored.containsKey(KEY_LLM_BASE_URL)) {
            llmRuntimeProperties.setBaseUrl(nullToEmpty(stored.get(KEY_LLM_BASE_URL)));
        }
        if (stored.containsKey(KEY_LLM_MODEL) && StringUtils.hasText(stored.get(KEY_LLM_MODEL))) {
            llmRuntimeProperties.setModel(stored.get(KEY_LLM_MODEL).trim());
        }
        if (stored.containsKey(KEY_LLM_API_KEY)) {
            llmRuntimeProperties.setApiKey(nullToEmpty(stored.get(KEY_LLM_API_KEY)));
        }
    }

    private void seedMissing(Map<String, String> stored) {
        Map<String, String> seed = new LinkedHashMap<>();
        putIfMissing(seed, stored, KEY_REAL_ENABLED, Boolean.toString(Boolean.TRUE.equals(collectorProperties.getRealEnabled())));
        putIfMissing(seed, stored, KEY_USER_DATA_DIR, nullToEmpty(collectorProperties.getUserDataDir()));
        putIfMissing(seed, stored, KEY_HEADLESS, Boolean.toString(Boolean.TRUE.equals(collectorProperties.getHeadless())));
        putIfMissing(seed, stored, KEY_TARGET_LIMIT, Integer.toString(defaultInt(collectorProperties.getTargetLimit(), 300)));
        putIfMissing(seed, stored, KEY_PAGE_TIMEOUT_MS, Integer.toString(defaultInt(collectorProperties.getPageTimeoutMs(), 30000)));
        putIfMissing(seed, stored, KEY_BOSS_EXTERNAL_ENABLED, Boolean.toString(Boolean.TRUE.equals(collectorProperties.getBossExternalEnabled())));
        putIfMissing(seed, stored, KEY_BOSS_EXTERNAL_COMMAND, nullToEmpty(collectorProperties.getBossExternalCommand()));
        putIfMissing(seed, stored, KEY_BOSS_EXTERNAL_TIMEOUT_MS, Integer.toString(defaultInt(collectorProperties.getBossExternalTimeoutMs(), 120000)));
        putIfMissing(seed, stored, KEY_LLM_PROTOCOL, protocol().name());
        putIfMissing(seed, stored, KEY_LLM_BASE_URL, nullToEmpty(llmRuntimeProperties.getBaseUrl()));
        putIfMissing(seed, stored, KEY_LLM_MODEL, nullToEmpty(llmRuntimeProperties.getModel()));
        if (!seed.isEmpty()) {
            appSettingRepository.upsertAll(seed);
        }
    }

    private void putIfMissing(Map<String, String> seed, Map<String, String> stored, String key, String value) {
        if (!stored.containsKey(key)) {
            seed.put(key, value);
        }
    }

    private List<LlmProviderOptionResponse> llmProviderOptions() {
        return List.of(
                option(
                        "deepseek",
                        "DeepSeek",
                        LlmProtocol.OPENAI_COMPATIBLE,
                        "https://api.deepseek.com/v1",
                        "deepseek-chat",
                        List.of("deepseek-chat", "deepseek-reasoner"),
                        "云端 OpenAI 兼容接口，适合国内网络环境下直接配置 API Key 使用"),
                option(
                        "openai",
                        "OpenAI",
                        LlmProtocol.OPENAI_COMPATIBLE,
                        "https://api.openai.com/v1",
                        "gpt-4.1-mini",
                        List.of("gpt-4.1-mini", "gpt-4o-mini"),
                        "标准 OpenAI Chat Completions 协议"),
                option(
                        "dashscope",
                        "通义千问 DashScope",
                        LlmProtocol.OPENAI_COMPATIBLE,
                        "https://dashscope.aliyuncs.com/compatible-mode/v1",
                        "qwen-plus",
                        List.of("qwen-plus", "qwen-turbo"),
                        "DashScope OpenAI 兼容模式"),
                option(
                        "siliconflow",
                        "硅基流动",
                        LlmProtocol.OPENAI_COMPATIBLE,
                        "https://api.siliconflow.cn/v1",
                        "Qwen/Qwen2.5-7B-Instruct",
                        List.of("Qwen/Qwen2.5-7B-Instruct", "deepseek-ai/DeepSeek-V3"),
                        "OpenAI 兼容聚合模型服务"),
                option(
                        "ollama",
                        "本地 Ollama",
                        LlmProtocol.OLLAMA,
                        "http://localhost:11434",
                        "qwen2.5:7b",
                        List.of("qwen2.5:7b", "llama3.1:8b"),
                        "本地模型服务，不需要 API Key"),
                option(
                        "anthropic",
                        "Anthropic Claude",
                        LlmProtocol.ANTHROPIC,
                        "https://api.anthropic.com",
                        "claude-3-5-haiku-latest",
                        List.of("claude-3-5-haiku-latest", "claude-3-5-sonnet-latest"),
                        "Anthropic Messages API 原生协议"),
                option(
                        "gemini",
                        "Google Gemini",
                        LlmProtocol.GEMINI,
                        "https://generativelanguage.googleapis.com",
                        "gemini-1.5-flash",
                        List.of("gemini-1.5-flash", "gemini-1.5-pro"),
                        "Google Gemini generateContent 原生协议"),
                option(
                        "custom-openai-compatible",
                        "其他 OpenAI 兼容服务",
                        LlmProtocol.OPENAI_COMPATIBLE,
                        "",
                        "",
                        List.of("按厂商控制台模型 ID 填写"),
                        "适用于自建网关或其它兼容 /chat/completions 的模型服务"));
    }

    private LlmProviderOptionResponse option(String code,
                                             String name,
                                             LlmProtocol protocol,
                                             String defaultBaseUrl,
                                             String defaultModel,
                                             List<String> modelExamples,
                                             String description) {
        return LlmProviderOptionResponse.builder()
                .code(code)
                .name(name)
                .protocol(protocol.name())
                .defaultBaseUrl(defaultBaseUrl)
                .defaultModel(defaultModel)
                .apiKeyRequired(protocol.requiresApiKey())
                .modelExamples(modelExamples)
                .description(description)
                .build();
    }

    private AppSettingsResponse buildResponse() {
        return AppSettingsResponse.builder()
                .collectorRealEnabled(Boolean.TRUE.equals(collectorProperties.getRealEnabled()))
                .collectorUserDataDir(nullToEmpty(collectorProperties.getUserDataDir()))
                .collectorHeadless(Boolean.TRUE.equals(collectorProperties.getHeadless()))
                .collectorTargetLimit(defaultInt(collectorProperties.getTargetLimit(), 300))
                .collectorPageTimeoutMs(defaultInt(collectorProperties.getPageTimeoutMs(), 30000))
                .bossExternalCollectorEnabled(Boolean.TRUE.equals(collectorProperties.getBossExternalEnabled()))
                .bossExternalCollectorCommand(nullToEmpty(collectorProperties.getBossExternalCommand()))
                .bossExternalCollectorTimeoutMs(defaultInt(collectorProperties.getBossExternalTimeoutMs(), 120000))
                .llmProtocol(protocol().name())
                .llmBaseUrl(nullToEmpty(llmRuntimeProperties.getBaseUrl()))
                .llmModel(nullToEmpty(llmRuntimeProperties.getModel()))
                .llmApiKeyConfigured(StringUtils.hasText(llmRuntimeProperties.getApiKey()))
                .dailyCron(nullToEmpty(collectorProperties.getDailyCron()))
                .build();
    }

    private boolean parseBoolean(String value, Boolean fallback) {
        if (!StringUtils.hasText(value)) {
            return Boolean.TRUE.equals(fallback);
        }
        return Boolean.parseBoolean(value.trim());
    }

    private Integer parseInteger(String value, Integer fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private int defaultInt(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private LlmProtocol protocol() {
        return llmRuntimeProperties.getProtocol() == null
                ? LlmProtocol.OPENAI_COMPATIBLE
                : llmRuntimeProperties.getProtocol();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
