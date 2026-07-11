package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for skill ranking.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SkillRankingItemResponse {

    private Integer rankNo;

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private Integer jobCount;

    private Integer mentionCount;

    private BigDecimal avgConfidence;

    private BigDecimal avgSalaryMin;

    private BigDecimal avgSalaryMax;

    private BigDecimal trendChangeRate;
}
