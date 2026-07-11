package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Daily raw snapshot entity for a collected job posting.
 */
@Data
@TableName("job_posting_snapshot")
public class JobPostingSnapshotEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("job_id")
    private Long jobId;

    @TableField("task_run_id")
    private Long taskRunId;

    @TableField("direction_id")
    private Long directionId;

    @TableField("snapshot_date")
    private LocalDate snapshotDate;

    @TableField("raw_title")
    private String rawTitle;

    @TableField("raw_description")
    private String rawDescription;

    @TableField("raw_json")
    private String rawJson;

    @TableField("content_hash")
    private String contentHash;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
