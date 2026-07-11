package com.example.boss.domain;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Score breakdown produced for one learning recommendation candidate.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LearningRecommendationScore {

    private int currentLevel;

    private int targetLevel;

    private BigDecimal marketHeatScore;

    private BigDecimal trendGrowthScore;

    private BigDecimal personalGapScore;

    private BigDecimal salarySignalScore;

    private BigDecimal foundationWeightScore;

    private BigDecimal priorityScore;
}
