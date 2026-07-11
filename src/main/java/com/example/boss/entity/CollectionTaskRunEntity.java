package com.example.boss.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Collection task run entity for one platform and one search condition.
 */
@Data
@TableName("collection_task_run")
public class CollectionTaskRunEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("task_id")
    private Long taskId;

    @TableField("platform_id")
    private Long platformId;

    @TableField("direction_id")
    private Long directionId;

    @TableField("search_condition_id")
    private Long searchConditionId;

    @TableField("status")
    private String status;

    @TableField("page_count")
    private Integer pageCount;

    @TableField("fetched_count")
    private Integer fetchedCount;

    @TableField("saved_count")
    private Integer savedCount;

    @TableField("failure_type")
    private String failureType;

    @TableField("failure_message")
    private String failureMessage;

    @TableField("manual_action_hint")
    private String manualActionHint;

    @TableField("started_at")
    private LocalDateTime startedAt;

    @TableField("finished_at")
    private LocalDateTime finishedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
