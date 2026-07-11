package com.example.boss.domain;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for deterministic learning recommendation scoring rules.
 */
class LearningRecommendationScorerTests {

    /**
     * Verifies the documented weighted total score formula.
     */
    @Test
    void calculatesWeightedPriorityScore() {
        LearningRecommendationScore score = LearningRecommendationScorer.score(
                LearningRecommendationScoreInput.builder()
                        .jobCount(80)
                        .maxJobCount(80)
                        .recentJobCount(20)
                        .previousJobCount(5)
                        .currentLevel(1)
                        .marketRank(1)
                        .avgSalaryMax(BigDecimal.valueOf(30000))
                        .maxAvgSalaryMax(BigDecimal.valueOf(30000))
                        .category("backend")
                        .build());

        assertThat(score.getCurrentLevel()).isEqualTo(1);
        assertThat(score.getTargetLevel()).isEqualTo(4);
        assertThat(score.getMarketHeatScore()).isEqualByComparingTo("100.00");
        assertThat(score.getTrendGrowthScore()).isEqualByComparingTo("100.00");
        assertThat(score.getPersonalGapScore()).isEqualByComparingTo("60.00");
        assertThat(score.getSalarySignalScore()).isEqualByComparingTo("100.00");
        assertThat(score.getFoundationWeightScore()).isEqualByComparingTo("0.00");
        assertThat(score.getPriorityScore()).isEqualByComparingTo("80.00");
    }

    /**
     * Verifies missing market and salary signals produce zero sub-scores while foundation skills keep their weight.
     */
    @Test
    void handlesMissingSignalsAndFoundationWeight() {
        LearningRecommendationScore score = LearningRecommendationScorer.score(
                LearningRecommendationScoreInput.builder()
                        .jobCount(0)
                        .maxJobCount(0)
                        .recentJobCount(0)
                        .previousJobCount(10)
                        .currentLevel(null)
                        .marketRank(31)
                        .avgSalaryMax(null)
                        .maxAvgSalaryMax(BigDecimal.ZERO)
                        .category("foundation")
                        .build());

        assertThat(score.getCurrentLevel()).isEqualTo(0);
        assertThat(score.getTargetLevel()).isEqualTo(2);
        assertThat(score.getMarketHeatScore()).isEqualByComparingTo("0.00");
        assertThat(score.getTrendGrowthScore()).isEqualByComparingTo("0.00");
        assertThat(score.getPersonalGapScore()).isEqualByComparingTo("40.00");
        assertThat(score.getSalarySignalScore()).isEqualByComparingTo("0.00");
        assertThat(score.getFoundationWeightScore()).isEqualByComparingTo("100.00");
        assertThat(score.getPriorityScore()).isEqualByComparingTo("20.00");
    }

    /**
     * Verifies market rank ranges map to the documented target levels.
     */
    @Test
    void marketRankDeterminesTargetLevel() {
        assertThat(scoreWithRank(null).getTargetLevel()).isEqualTo(4);
        assertThat(scoreWithRank(10).getTargetLevel()).isEqualTo(4);
        assertThat(scoreWithRank(11).getTargetLevel()).isEqualTo(3);
        assertThat(scoreWithRank(30).getTargetLevel()).isEqualTo(3);
        assertThat(scoreWithRank(31).getTargetLevel()).isEqualTo(2);
    }

    /**
     * Verifies sub-scores and personal levels are bounded before total scoring.
     */
    @Test
    void clampsScoreInputsToSupportedRanges() {
        LearningRecommendationScore score = LearningRecommendationScorer.score(
                LearningRecommendationScoreInput.builder()
                        .jobCount(150)
                        .maxJobCount(100)
                        .recentJobCount(0)
                        .previousJobCount(0)
                        .currentLevel(8)
                        .marketRank(1)
                        .avgSalaryMax(BigDecimal.valueOf(50000))
                        .maxAvgSalaryMax(BigDecimal.valueOf(25000))
                        .category("backend")
                        .build());

        assertThat(score.getCurrentLevel()).isEqualTo(5);
        assertThat(score.getPersonalGapScore()).isEqualByComparingTo("0.00");
        assertThat(score.getMarketHeatScore()).isEqualByComparingTo("100.00");
        assertThat(score.getSalarySignalScore()).isEqualByComparingTo("100.00");
        assertThat(score.getPriorityScore()).isEqualByComparingTo("45.00");
    }

    /**
     * Builds a minimal score result for target level assertions.
     *
     * @param rank market rank
     * @return calculated score result
     */
    private LearningRecommendationScore scoreWithRank(Integer rank) {
        return LearningRecommendationScorer.score(
                LearningRecommendationScoreInput.builder()
                        .marketRank(rank)
                        .build());
    }
}
