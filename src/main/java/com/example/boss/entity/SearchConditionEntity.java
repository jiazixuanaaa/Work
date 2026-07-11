package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Search condition table entity used by collection tasks.
 */
@Data
@TableName("search_condition")
public class SearchConditionEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("direction_id")
    private Long directionId;

    @TableField("keyword")
    private String keyword;

    @TableField("city_scope")
    private String cityScope;

    @TableField("city_name")
    private String cityName;

    @TableField("experience")
    private String experience;

    @TableField("salary_range")
    private String salaryRange;

    @TableField("enabled")
    private Boolean enabled;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
