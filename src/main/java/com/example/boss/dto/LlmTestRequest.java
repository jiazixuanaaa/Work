package com.example.boss.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Optional draft LLM settings tested without persisting or changing active runtime configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LlmTestRequest {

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
}
