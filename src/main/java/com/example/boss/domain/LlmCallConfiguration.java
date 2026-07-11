package com.example.boss.domain;

import com.example.boss.enums.LlmProtocol;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Immutable-by-convention LLM call settings used to isolate draft configuration tests from runtime state.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LlmCallConfiguration {

    private LlmProtocol protocol;

    private String baseUrl;

    private String apiKey;

    private String model;
}
