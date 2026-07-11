package com.example.boss.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of testing the current runtime LLM configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LlmTestResponse {

    private Boolean success;

    private String message;

    private String provider;

    private String model;

    private Integer extractedSkillCount;
}
