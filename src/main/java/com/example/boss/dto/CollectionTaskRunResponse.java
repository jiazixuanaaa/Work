package com.example.boss.dto;

import com.example.boss.enums.TaskStatus;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detail response for one collection task run.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionTaskRunResponse {

    private Long id;

    private Long platformId;

    private String platformName;

    private Long directionId;

    private String directionName;

    private Long searchConditionId;

    private String keyword;

    private TaskStatus status;

    private Integer pageCount;

    private Integer fetchedCount;

    private Integer savedCount;

    private String failureType;

    private String failureMessage;

    private String manualActionHint;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;
}
