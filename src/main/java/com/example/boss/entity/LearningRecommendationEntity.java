package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Learning recommendation entity generated from market demand and personal gap.
 */
@Data
@TableName("learning_recommendation")
public class LearningRecommendationEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("direction_id")
    private Long directionId;

    @TableField("skill_id")
    private Long skillId;

    @TableField("skill_name")
    private String skillName;

    @TableField("normalized_name")
    private String normalizedName;

    @TableField("category")
    private String category;

    @TableField("stat_start_date")
    private LocalDate statStartDate;

    @TableField("stat_end_date")
    private LocalDate statEndDate;

    @TableField("priority_score")
    private BigDecimal priorityScore;

    @TableField("market_heat_score")
    private BigDecimal marketHeatScore;

    @TableField("trend_growth_score")
    private BigDecimal trendGrowthScore;

    @TableField("personal_gap_score")
    private BigDecimal personalGapScore;

    @TableField("salary_signal_score")
    private BigDecimal salarySignalScore;

    @TableField("foundation_weight_score")
    private BigDecimal foundationWeightScore;

    @TableField("current_level")
    private Integer currentLevel;

    @TableField("target_level")
    private Integer targetLevel;

    @TableField("evidence_summary")
    private String evidenceSummary;

    @TableField("ai_explanation")
    private String aiExplanation;

    @TableField("generated_at")
    private LocalDateTime generatedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
