package com.example.boss.service.impl;

import com.example.boss.client.LlmClient;
import com.example.boss.config.CollectorProperties;
import com.example.boss.config.LlmRuntimeProperties;
import com.example.boss.dto.AppSettingsResponse;
import com.example.boss.dto.BrowserProfileOptionResponse;
import com.example.boss.dto.LlmTestRequest;
import com.example.boss.dto.LlmTestResponse;
import com.example.boss.dto.UpdateAppSettingsRequest;
import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.enums.CollectionMode;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.LlmProtocol;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.AppSettingRepository;
import com.example.boss.service.BrowserProfileDiscoveryService;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for runtime settings updates.
 */
class SettingsServiceImplTests {

    private final AppSettingRepository appSettingRepository = mock(AppSettingRepository.class);

    private final LlmClient llmClient = mock(LlmClient.class);

    private final BrowserProfileDiscoveryService browserProfileDiscoveryService =
            mock(BrowserProfileDiscoveryService.class);

    private final CollectorProperties collectorProperties = new CollectorProperties();

    private final LlmRuntimeProperties llmRuntimeProperties = new LlmRuntimeProperties(
            LlmProtocol.OPENAI_COMPATIBLE.name(),
            "",
            "",
            "gpt-4.1-mini");

    @TempDir
    private Path tempDir;

    private final SettingsServiceImpl service = new SettingsServiceImpl(
            appSettingRepository,
            collectorProperties,
            llmRuntimeProperties,
            llmClient,
            browserProfileDiscoveryService);

    /**
     * Verifies updating the API key changes runtime readiness without returning the secret value.
     */
    @Test
    void updateStoresLlmApiKeyWithoutReturningSecret() {
        AppSettingsResponse response = service.update(UpdateAppSettingsRequest.builder()
                .llmApiKey(" sk-test ")
                .build());

        assertThat(llmRuntimeProperties.getApiKey()).isEqualTo("sk-test");
        assertThat(response.getLlmApiKeyConfigured()).isTrue();
        assertThat(response.toString()).doesNotContain("sk-test");
        ArgumentCaptor<Map<String, String>> captor = settingCaptor();
        verify(appSettingRepository).upsertAll(captor.capture());
        assertThat(captor.getValue()).containsEntry(SettingsServiceImpl.KEY_LLM_API_KEY, "sk-test");
    }

    /**
     * Verifies clearing the API key persists an empty override and updates runtime readiness.
     */
    @Test
    void updateClearsLlmApiKeyWhenRequested() {
        llmRuntimeProperties.setProtocol(LlmProtocol.OLLAMA);
        llmRuntimeProperties.setBaseUrl("http://localhost:11434");
        llmRuntimeProperties.setApiKey("sk-existing");

        AppSettingsResponse response = service.update(UpdateAppSettingsRequest.builder()
                .llmApiKey("sk-new")
                .clearLlmApiKey(true)
                .build());

        assertThat(llmRuntimeProperties.getApiKey()).isEmpty();
        assertThat(response.getLlmApiKeyConfigured()).isFalse();
        ArgumentCaptor<Map<String, String>> captor = settingCaptor();
        verify(appSettingRepository).upsertAll(captor.capture());
        assertThat(captor.getValue()).containsEntry(SettingsServiceImpl.KEY_LLM_API_KEY, "");
    }

    /**
     * Verifies a cloud protocol cannot be left without an API key by a partial clear request.
     */
    @Test
    void updateRejectsClearingRequiredCloudApiKey() {
        llmRuntimeProperties.setBaseUrl("https://api.openai.com/v1");
        llmRuntimeProperties.setApiKey("sk-existing");

        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .clearLlmApiKey(true)
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("LLM API Key");
                });

        assertThat(llmRuntimeProperties.getApiKey()).isEqualTo("sk-existing");
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies updating the LLM protocol persists the selected wire protocol and returns it.
     */
    @Test
    void updateStoresLlmProtocol() {
        AppSettingsResponse response = service.update(UpdateAppSettingsRequest.builder()
                .llmProtocol(LlmProtocol.OLLAMA.name())
                .llmBaseUrl(" http://localhost:11434 ")
                .llmModel(" qwen2.5:7b ")
                .build());

        assertThat(llmRuntimeProperties.getProtocol()).isEqualTo(LlmProtocol.OLLAMA);
        assertThat(llmRuntimeProperties.getBaseUrl()).isEqualTo("http://localhost:11434");
        assertThat(llmRuntimeProperties.getModel()).isEqualTo("qwen2.5:7b");
        assertThat(response.getLlmProtocol()).isEqualTo(LlmProtocol.OLLAMA.name());
        ArgumentCaptor<Map<String, String>> captor = settingCaptor();
        verify(appSettingRepository).upsertAll(captor.capture());
        assertThat(captor.getValue())
                .containsEntry(SettingsServiceImpl.KEY_LLM_PROTOCOL, LlmProtocol.OLLAMA.name())
                .containsEntry(SettingsServiceImpl.KEY_LLM_BASE_URL, "http://localhost:11434")
                .containsEntry(SettingsServiceImpl.KEY_LLM_MODEL, "qwen2.5:7b");
    }

    /**
     * Verifies BOSS external worker settings are persisted and reflected in the runtime collector.
     */
    @Test
    void updateStoresBossExternalWorkerSettings() {
        AppSettingsResponse response = service.update(UpdateAppSettingsRequest.builder()
                .bossExternalCollectorEnabled(true)
                .bossExternalCollectorCommand(" python G:\\tools\\boss-worker.py ")
                .bossExternalCollectorTimeoutMs(90000)
                .build());

        assertThat(collectorProperties.getBossExternalEnabled()).isTrue();
        assertThat(collectorProperties.getBossExternalCommand()).isEqualTo("python G:\\tools\\boss-worker.py");
        assertThat(collectorProperties.getBossExternalTimeoutMs()).isEqualTo(90000);
        assertThat(response.getBossExternalCollectorEnabled()).isTrue();
        ArgumentCaptor<Map<String, String>> captor = settingCaptor();
        verify(appSettingRepository).upsertAll(captor.capture());
        assertThat(captor.getValue())
                .containsEntry(SettingsServiceImpl.KEY_BOSS_EXTERNAL_ENABLED, "true")
                .containsEntry(SettingsServiceImpl.KEY_BOSS_EXTERNAL_COMMAND, "python G:\\tools\\boss-worker.py")
                .containsEntry(SettingsServiceImpl.KEY_BOSS_EXTERNAL_TIMEOUT_MS, "90000");
    }

    /**
     * Verifies settings options expose BOSS worker hints for the frontend configuration page.
     */
    @Test
    void optionsExposeBossExternalWorkerHints() {
        when(browserProfileDiscoveryService.discover()).thenReturn(List.of(BrowserProfileOptionResponse.builder()
                .browserCode("chrome")
                .browserName("Google Chrome")
                .userDataDir("C:\\Users\\tester\\Chrome\\User Data")
                .recommended(true)
                .setupHint("先登录招聘平台")
                .build()));

        assertThat(service.options().getBossExternalCollectorCommandExamples()).isNotEmpty();
        assertThat(service.options().getBossExternalCollectorOutputContract()).contains("jobs");
        assertThat(service.options().getBrowserProfiles()).hasSize(1);
        assertThat(service.options().getBrowserProfileDiscoveryMessage()).contains("自动检测到 1 个");
        assertThat(service.options().getCollectionPlatforms()).hasSize(6);
        assertThat(service.options().getCollectionPlatforms())
                .filteredOn(platform -> "boss".equals(platform.getCode()))
                .singleElement()
                .satisfies(platform -> {
                    assertThat(platform.getRecommendedMode()).isEqualTo(CollectionMode.AUTHORIZED_BROWSER);
                    assertThat(platform.getSupportedModes())
                            .containsExactly(CollectionMode.AUTHORIZED_BROWSER, CollectionMode.EXTERNAL_WORKER);
                });
    }

    /**
     * Verifies draft LLM settings are tested through an isolated configuration and never persisted.
     */
    @Test
    void testLlmUsesDraftConfigurationWithoutChangingRuntimeSettings() {
        llmRuntimeProperties.setProtocol(LlmProtocol.OPENAI_COMPATIBLE);
        llmRuntimeProperties.setBaseUrl("https://api.openai.com/v1");
        llmRuntimeProperties.setApiKey("runtime-key");
        llmRuntimeProperties.setModel("runtime-model");
        when(llmClient.extractSkills(any(LlmSkillExtractionInput.class), any(LlmCallConfiguration.class)))
                .thenReturn(SkillExtractionResult.builder().skills(List.of()).summary("ok").build());

        LlmTestResponse response = service.testLlm(LlmTestRequest.builder()
                .llmProtocol(LlmProtocol.ANTHROPIC.name())
                .llmBaseUrl("https://api.anthropic.com")
                .llmModel("claude-test")
                .llmApiKey("draft-key")
                .build());

        ArgumentCaptor<LlmCallConfiguration> captor = ArgumentCaptor.forClass(LlmCallConfiguration.class);
        verify(llmClient).extractSkills(any(LlmSkillExtractionInput.class), captor.capture());
        assertThat(response.getSuccess()).isTrue();
        assertThat(response.getProvider()).isEqualTo("anthropic");
        assertThat(response.getModel()).isEqualTo("claude-test");
        assertThat(captor.getValue().getApiKey()).isEqualTo("draft-key");
        assertThat(llmRuntimeProperties.getBaseUrl()).isEqualTo("https://api.openai.com/v1");
        assertThat(llmRuntimeProperties.getApiKey()).isEqualTo("runtime-key");
        assertThat(llmRuntimeProperties.getModel()).isEqualTo("runtime-model");
        verify(appSettingRepository, never()).upsertAll(any());
    }

    /**
     * Verifies a saved key is not reused when a draft points to another cloud endpoint.
     */
    @Test
    void testLlmRequiresNewKeyForDifferentCloudEndpoint() {
        llmRuntimeProperties.setProtocol(LlmProtocol.OPENAI_COMPATIBLE);
        llmRuntimeProperties.setBaseUrl("https://api.openai.com/v1");
        llmRuntimeProperties.setApiKey("runtime-key");
        llmRuntimeProperties.setModel("runtime-model");

        LlmTestResponse response = service.testLlm(LlmTestRequest.builder()
                .llmProtocol(LlmProtocol.OPENAI_COMPATIBLE.name())
                .llmBaseUrl("https://api.deepseek.com/v1")
                .llmModel("deepseek-chat")
                .build());

        assertThat(response.getSuccess()).isFalse();
        assertThat(response.getMessage()).contains("API Key");
        verify(llmClient, never()).extractSkills(any(LlmSkillExtractionInput.class), any(LlmCallConfiguration.class));
        verify(appSettingRepository, never()).upsertAll(any());
    }

    /**
     * Verifies a draft model change may safely reuse the key for the same saved protocol and endpoint.
     */
    @Test
    void testLlmReusesSavedKeyOnlyForSameEndpoint() {
        llmRuntimeProperties.setProtocol(LlmProtocol.OPENAI_COMPATIBLE);
        llmRuntimeProperties.setBaseUrl("https://api.openai.com/v1/");
        llmRuntimeProperties.setApiKey("runtime-key");
        llmRuntimeProperties.setModel("runtime-model");
        when(llmClient.extractSkills(any(LlmSkillExtractionInput.class), any(LlmCallConfiguration.class)))
                .thenReturn(SkillExtractionResult.builder().skills(List.of()).summary("ok").build());

        LlmTestResponse response = service.testLlm(LlmTestRequest.builder()
                .llmBaseUrl("https://api.openai.com/v1")
                .llmModel("new-model")
                .build());

        ArgumentCaptor<LlmCallConfiguration> captor = ArgumentCaptor.forClass(LlmCallConfiguration.class);
        verify(llmClient).extractSkills(any(LlmSkillExtractionInput.class), captor.capture());
        assertThat(response.getSuccess()).isTrue();
        assertThat(captor.getValue().getApiKey()).isEqualTo("runtime-key");
    }

    /**
     * Verifies enabling authorized collection accepts an existing readable directory.
     */
    @Test
    void updateAcceptsDetectedBrowserUserDataDirectory() {
        AppSettingsResponse response = service.update(UpdateAppSettingsRequest.builder()
                .collectorRealEnabled(true)
                .collectorUserDataDir(tempDir.toString())
                .build());

        assertThat(response.getCollectorRealEnabled()).isTrue();
        assertThat(response.getCollectorUserDataDir()).isEqualTo(tempDir.toString());
        verify(appSettingRepository).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies an invalid browser directory is rejected before runtime settings are modified.
     */
    @Test
    void updateRejectsMissingBrowserUserDataDirectory() {
        Path missingDirectory = tempDir.resolve("missing-profile");

        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .collectorRealEnabled(true)
                .collectorUserDataDir(missingDirectory.toString())
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("不存在");
                });

        assertThat(collectorProperties.getRealEnabled()).isFalse();
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies enabling real collection requires a browser user data directory.
     */
    @Test
    void updateRejectsRealCollectionWithoutBrowserUserDataDir() {
        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .collectorRealEnabled(true)
                .collectorUserDataDir(" ")
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("浏览器用户数据目录");
                });

        assertThat(collectorProperties.getRealEnabled()).isFalse();
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies enabling the BOSS external worker requires a local command.
     */
    @Test
    void updateRejectsBossExternalWorkerWithoutCommand() {
        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .bossExternalCollectorEnabled(true)
                .bossExternalCollectorCommand(" ")
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("worker 命令");
                });

        assertThat(collectorProperties.getBossExternalEnabled()).isFalse();
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies cloud LLM protocols require an API key when core LLM settings are changed.
     */
    @Test
    void updateRejectsCloudLlmCoreSettingsWithoutApiKey() {
        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .llmProtocol(LlmProtocol.ANTHROPIC.name())
                .llmBaseUrl("https://api.anthropic.com")
                .llmModel("claude-3-5-haiku-latest")
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("LLM API Key");
                });

        assertThat(llmRuntimeProperties.getProtocol()).isEqualTo(LlmProtocol.OPENAI_COMPATIBLE);
        assertThat(llmRuntimeProperties.getBaseUrl()).isEmpty();
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies malformed or non-HTTP LLM endpoints are rejected before runtime state changes.
     */
    @Test
    void updateRejectsInvalidLlmBaseUrl() {
        assertThatThrownBy(() -> service.update(UpdateAppSettingsRequest.builder()
                .llmProtocol(LlmProtocol.OLLAMA.name())
                .llmBaseUrl("localhost:11434")
                .llmModel("qwen2.5:7b")
                .build()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(exception.getMessage()).contains("http 或 https");
                });

        assertThat(llmRuntimeProperties.getProtocol()).isEqualTo(LlmProtocol.OPENAI_COMPATIBLE);
        verify(appSettingRepository, never()).upsertAll(org.mockito.ArgumentMatchers.any());
    }

    /**
     * Verifies persisted API keys override environment defaults without seeding secrets into storage.
     */
    @Test
    void initializeAppliesStoredApiKeyWithoutSeedingEnvironmentSecret() {
        LlmRuntimeProperties environmentProperties = new LlmRuntimeProperties(
                LlmProtocol.OPENAI_COMPATIBLE.name(),
                "https://example.test/v1",
                "sk-env",
                "gpt-4.1-mini");
        SettingsServiceImpl environmentService = new SettingsServiceImpl(
                appSettingRepository,
                collectorProperties,
                environmentProperties,
                llmClient,
                browserProfileDiscoveryService);
        when(appSettingRepository.loadAll()).thenReturn(Map.of(SettingsServiceImpl.KEY_LLM_API_KEY, "sk-db"));

        environmentService.initialize();

        assertThat(environmentProperties.getApiKey()).isEqualTo("sk-db");
        ArgumentCaptor<Map<String, String>> captor = settingCaptor();
        verify(appSettingRepository).upsertAll(captor.capture());
        assertThat(captor.getValue()).doesNotContainKey(SettingsServiceImpl.KEY_LLM_API_KEY);
    }

    private ArgumentCaptor<Map<String, String>> settingCaptor() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> captor = ArgumentCaptor.forClass((Class) Map.class);
        return captor;
    }
}
