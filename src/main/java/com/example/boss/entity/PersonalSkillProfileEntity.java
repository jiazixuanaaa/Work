package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Personal skill level profile entity.
 */
@Data
@TableName("personal_skill_profile")
public class PersonalSkillProfileEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("skill_id")
    private Long skillId;

    @TableField("skill_name")
    private String skillName;

    @TableField("normalized_name")
    private String normalizedName;

    @TableField("category")
    private String category;

    @TableField("current_level")
    private Integer currentLevel;

    @TableField("target_level")
    private Integer targetLevel;

    @TableField("priority_enabled")
    private Boolean priorityEnabled;

    @TableField("note")
    private String note;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
