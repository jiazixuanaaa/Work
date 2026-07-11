package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Normalized job posting entity.
 */
@Data
@TableName("job_posting")
public class JobPostingEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("platform_id")
    private Long platformId;

    @TableField("platform_job_id")
    private String platformJobId;

    @TableField("title")
    private String title;

    @TableField("company_name")
    private String companyName;

    @TableField("city")
    private String city;

    @TableField("salary_text")
    private String salaryText;

    @TableField("salary_min")
    private BigDecimal salaryMin;

    @TableField("salary_max")
    private BigDecimal salaryMax;

    @TableField("experience_requirement")
    private String experienceRequirement;

    @TableField("education_requirement")
    private String educationRequirement;

    @TableField("detail_url")
    private String detailUrl;

    @TableField("publish_time")
    private LocalDateTime publishTime;

    @TableField("first_seen_at")
    private LocalDateTime firstSeenAt;

    @TableField("last_seen_at")
    private LocalDateTime lastSeenAt;

    @TableField("content_hash")
    private String contentHash;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
