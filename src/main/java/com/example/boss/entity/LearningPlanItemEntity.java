package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Learning plan item entity for one planned study week.
 */
@Data
@TableName("learning_plan_item")
public class LearningPlanItemEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("recommendation_id")
    private Long recommendationId;

    @TableField("direction_id")
    private Long directionId;

    @TableField("week_no")
    private Integer weekNo;

    @TableField("skill_name")
    private String skillName;

    @TableField("normalized_name")
    private String normalizedName;

    @TableField("current_level")
    private Integer currentLevel;

    @TableField("target_level")
    private Integer targetLevel;

    @TableField("learning_goal")
    private String learningGoal;

    @TableField("practice_task")
    private String practiceTask;

    @TableField("acceptance_criteria")
    private String acceptanceCriteria;

    @TableField("status")
    private String status;

    @TableField("planned_start_date")
    private LocalDate plannedStartDate;

    @TableField("planned_end_date")
    private LocalDate plannedEndDate;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
