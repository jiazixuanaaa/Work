package com.example.boss.dto;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Frontend option metadata for one supported LLM provider or protocol preset.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LlmProviderOptionResponse {

    private String code;

    private String name;

    private String protocol;

    private String defaultBaseUrl;

    private String defaultModel;

    private Boolean apiKeyRequired;

    private List<String> modelExamples;

    private String description;
}
