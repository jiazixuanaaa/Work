package com.example.boss.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Input payload sent to the LLM for one job snapshot skill extraction.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LlmSkillExtractionInput {

    private Long snapshotId;

    private String title;

    private String companyName;

    private String city;

    private String salaryText;

    private String rawDescription;

    private String directionName;
}
