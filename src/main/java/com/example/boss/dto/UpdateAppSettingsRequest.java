package com.example.boss.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for updating runtime application settings from the admin console.
 *
 * <p>All fields are optional; only non-null fields are applied. The LLM API key may be set or
 * cleared from the admin console, but it is never returned by the settings query API.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class UpdateAppSettingsRequest {

    private Boolean collectorRealEnabled;

    @Size(max = 500, message = "collectorUserDataDir must be at most 500 characters")
    private String collectorUserDataDir;

    private Boolean collectorHeadless;

    @Min(value = 1, message = "collectorTargetLimit must be at least 1")
    @Max(value = 1000, message = "collectorTargetLimit must be at most 1000")
    private Integer collectorTargetLimit;

    @Min(value = 1000, message = "collectorPageTimeoutMs must be at least 1000")
    @Max(value = 120000, message = "collectorPageTimeoutMs must be at most 120000")
    private Integer collectorPageTimeoutMs;

    private Boolean bossExternalCollectorEnabled;

    @Size(max = 1000, message = "bossExternalCollectorCommand must be at most 1000 characters")
    private String bossExternalCollectorCommand;

    @Min(value = 1000, message = "bossExternalCollectorTimeoutMs must be at least 1000")
    @Max(value = 600000, message = "bossExternalCollectorTimeoutMs must be at most 600000")
    private Integer bossExternalCollectorTimeoutMs;

    @Pattern(
            regexp = "OPENAI_COMPATIBLE|OLLAMA|ANTHROPIC|GEMINI",
            message = "llmProtocol must be OPENAI_COMPATIBLE, OLLAMA, ANTHROPIC, or GEMINI")
    private String llmProtocol;

    @Size(max = 255, message = "llmBaseUrl must be at most 255 characters")
    private String llmBaseUrl;

    @Size(max = 128, message = "llmModel must be at most 128 characters")
    private String llmModel;

    @Size(max = 1000, message = "llmApiKey must be at most 1000 characters")
    private String llmApiKey;

    private Boolean clearLlmApiKey;
}
