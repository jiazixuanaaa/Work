package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Skill extraction task entity for one job snapshot and prompt version.
 */
@Data
@TableName("skill_extraction_task")
public class SkillExtractionTaskEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("snapshot_id")
    private Long snapshotId;

    @TableField("provider")
    private String provider;

    @TableField("model")
    private String model;

    @TableField("prompt_version")
    private String promptVersion;

    @TableField("input_hash")
    private String inputHash;

    @TableField("status")
    private String status;

    @TableField("error_message")
    private String errorMessage;

    @TableField("started_at")
    private LocalDateTime startedAt;

    @TableField("finished_at")
    private LocalDateTime finishedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
