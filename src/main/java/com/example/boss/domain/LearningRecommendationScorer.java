package com.example.boss.domain;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculates learning recommendation scores from deterministic market and personal signals.
 */
public final class LearningRecommendationScorer {

    private static final BigDecimal MARKET_HEAT_WEIGHT = BigDecimal.valueOf(0.35);

    private static final BigDecimal TREND_GROWTH_WEIGHT = BigDecimal.valueOf(0.20);

    private static final BigDecimal PERSONAL_GAP_WEIGHT = BigDecimal.valueOf(0.25);

    private static final BigDecimal SALARY_SIGNAL_WEIGHT = BigDecimal.valueOf(0.10);

    private static final BigDecimal FOUNDATION_WEIGHT = BigDecimal.valueOf(0.10);

    /**
     * Prevents instantiation.
     */
    private LearningRecommendationScorer() {
    }

    /**
     * Calculates the score breakdown for one recommendation candidate.
     *
     * @param input market and personal skill scoring signals
     * @return calculated score breakdown
     */
    public static LearningRecommendationScore score(LearningRecommendationScoreInput input) {
        if (input == null) {
            throw new IllegalArgumentException("score input must not be null");
        }
        int currentLevel = clampLevel(input.getCurrentLevel());
        int targetLevel = targetLevelByMarketRank(input.getMarketRank());
        BigDecimal marketHeatScore = marketHeatScore(input.getJobCount(), input.getMaxJobCount());
        BigDecimal trendGrowthScore = trendGrowthScore(input.getRecentJobCount(), input.getPreviousJobCount());
        BigDecimal personalGapScore = score(Math.max(targetLevel - currentLevel, 0) * 100D / 5D);
        BigDecimal salarySignalScore = salarySignalScore(input.getAvgSalaryMax(), input.getMaxAvgSalaryMax());
        BigDecimal foundationWeightScore = score(isFoundationCategory(input.getCategory()) ? 100D : 0D);
        BigDecimal priorityScore = priorityScore(
                marketHeatScore,
                trendGrowthScore,
                personalGapScore,
                salarySignalScore,
                foundationWeightScore);
        return LearningRecommendationScore.builder()
                .currentLevel(currentLevel)
                .targetLevel(targetLevel)
                .marketHeatScore(marketHeatScore)
                .trendGrowthScore(trendGrowthScore)
                .personalGapScore(personalGapScore)
                .salarySignalScore(salarySignalScore)
                .foundationWeightScore(foundationWeightScore)
                .priorityScore(priorityScore)
                .build();
    }

    /**
     * Checks whether a skill category should receive the foundation weight score.
     *
     * @param category skill category code
     * @return true when the category is foundation
     */
    public static boolean isFoundationCategory(String category) {
        return SkillCategory.foundation.name().equals(category);
    }

    /**
     * Calculates market heat score from the candidate job count and direction maximum.
     *
     * @param jobCount candidate job count
     * @param maxJobCount max job count in the direction
     * @return market heat score
     */
    private static BigDecimal marketHeatScore(int jobCount, int maxJobCount) {
        return score(maxJobCount == 0 ? 0D : jobCount * 100D / maxJobCount);
    }

    /**
     * Calculates trend score from recent and previous seven-day job counts.
     *
     * @param recentJobCount recent window job count
     * @param previousJobCount previous window job count
     * @return trend growth score
     */
    private static BigDecimal trendGrowthScore(int recentJobCount, int previousJobCount) {
        int denominator = Math.max(previousJobCount, 1);
        double growthRate = (recentJobCount - previousJobCount) * 100D / denominator;
        return score(growthRate);
    }

    /**
     * Calculates salary signal score from candidate and direction salary maximums.
     *
     * @param avgSalaryMax candidate average salary maximum
     * @param maxAvgSalaryMax maximum average salary maximum in the direction
     * @return salary signal score
     */
    private static BigDecimal salarySignalScore(BigDecimal avgSalaryMax, BigDecimal maxAvgSalaryMax) {
        if (avgSalaryMax == null || maxAvgSalaryMax == null || maxAvgSalaryMax.compareTo(BigDecimal.ZERO) <= 0) {
            return score(0D);
        }
        return score(avgSalaryMax.multiply(BigDecimal.valueOf(100))
                .divide(maxAvgSalaryMax, 4, RoundingMode.HALF_UP)
                .doubleValue());
    }

    /**
     * Calculates weighted total priority score.
     *
     * @param marketHeatScore market heat score
     * @param trendGrowthScore trend growth score
     * @param personalGapScore personal gap score
     * @param salarySignalScore salary signal score
     * @param foundationWeightScore foundation weight score
     * @return weighted priority score
     */
    private static BigDecimal priorityScore(BigDecimal marketHeatScore,
                                            BigDecimal trendGrowthScore,
                                            BigDecimal personalGapScore,
                                            BigDecimal salarySignalScore,
                                            BigDecimal foundationWeightScore) {
        return marketHeatScore.multiply(MARKET_HEAT_WEIGHT)
                .add(trendGrowthScore.multiply(TREND_GROWTH_WEIGHT))
                .add(personalGapScore.multiply(PERSONAL_GAP_WEIGHT))
                .add(salarySignalScore.multiply(SALARY_SIGNAL_WEIGHT))
                .add(foundationWeightScore.multiply(FOUNDATION_WEIGHT))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Clamps a raw score to the supported 0-100 range and rounds to 2 decimals.
     *
     * @param value raw score
     * @return bounded score
     */
    private static BigDecimal score(double value) {
        double clamped = Math.max(0D, Math.min(value, 100D));
        return BigDecimal.valueOf(clamped).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Resolves target skill level from market rank.
     *
     * @param rankNo market rank
     * @return target skill level
     */
    private static int targetLevelByMarketRank(Integer rankNo) {
        if (rankNo == null || rankNo <= 10) {
            return 4;
        }
        if (rankNo <= 30) {
            return 3;
        }
        return 2;
    }

    /**
     * Keeps a personal skill level inside the allowed 0-5 range.
     *
     * @param value raw personal skill level
     * @return bounded skill level
     */
    private static int clampLevel(Integer value) {
        if (value == null) {
            return 0;
        }
        return Math.max(0, Math.min(value, 5));
    }
}
