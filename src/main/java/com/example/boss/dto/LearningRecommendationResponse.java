package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for one learning recommendation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LearningRecommendationResponse {

    private Long id;

    private Long directionId;

    private String directionName;

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private LocalDate statStartDate;

    private LocalDate statEndDate;

    private BigDecimal priorityScore;

    private BigDecimal marketHeatScore;

    private BigDecimal trendGrowthScore;

    private BigDecimal personalGapScore;

    private BigDecimal salarySignalScore;

    private BigDecimal foundationWeightScore;

    private Integer currentLevel;

    private Integer targetLevel;

    private String evidenceSummary;

    private String aiExplanation;

    private LocalDateTime generatedAt;
}
