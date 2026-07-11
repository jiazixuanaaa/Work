package com.example.boss.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Frontend response for runtime application settings.
 *
 * <p>Sensitive credentials such as the LLM API key are never included here. The response only
 * surfaces whether a key is currently configured from the environment or persisted settings.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AppSettingsResponse {

    private Boolean collectorRealEnabled;

    private String collectorUserDataDir;

    private Boolean collectorHeadless;

    private Integer collectorTargetLimit;

    private Integer collectorPageTimeoutMs;

    private Boolean bossExternalCollectorEnabled;

    private String bossExternalCollectorCommand;

    private Integer bossExternalCollectorTimeoutMs;

    private String llmProtocol;

    private String llmBaseUrl;

    private String llmModel;

    private Boolean llmApiKeyConfigured;

    private String dailyCron;
}
