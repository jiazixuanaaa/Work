package com.example.boss.domain;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Input values used by the deterministic learning recommendation scoring rule.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LearningRecommendationScoreInput {

    private int jobCount;

    private int maxJobCount;

    private int recentJobCount;

    private int previousJobCount;

    private Integer currentLevel;

    private Integer marketRank;

    private BigDecimal avgSalaryMax;

    private BigDecimal maxAvgSalaryMax;

    private String category;
}
