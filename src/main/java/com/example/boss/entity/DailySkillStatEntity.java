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
 * Daily aggregated market skill statistic entity.
 */
@Data
@TableName("daily_skill_stat")
public class DailySkillStatEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("stat_date")
    private LocalDate statDate;

    @TableField("direction_id")
    private Long directionId;

    @TableField("platform_id")
    private Long platformId;

    @TableField("skill_name")
    private String skillName;

    @TableField("normalized_name")
    private String normalizedName;

    @TableField("category")
    private String category;

    @TableField("job_count")
    private Integer jobCount;

    @TableField("mention_count")
    private Integer mentionCount;

    @TableField("avg_confidence")
    private BigDecimal avgConfidence;

    @TableField("avg_salary_min")
    private BigDecimal avgSalaryMin;

    @TableField("avg_salary_max")
    private BigDecimal avgSalaryMax;

    @TableField("rank_no")
    private Integer rankNo;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
