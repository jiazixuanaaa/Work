package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Skill extracted from one job snapshot.
 */
@Data
@TableName("job_skill")
public class JobSkillEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("snapshot_id")
    private Long snapshotId;

    @TableField("skill_id")
    private Long skillId;

    @TableField("skill_name")
    private String skillName;

    @TableField("normalized_name")
    private String normalizedName;

    @TableField("category")
    private String category;

    @TableField("confidence")
    private BigDecimal confidence;

    @TableField("evidence")
    private String evidence;

    @TableField("source")
    private String source;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
