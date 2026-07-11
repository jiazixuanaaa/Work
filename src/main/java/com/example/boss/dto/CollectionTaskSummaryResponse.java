package com.example.boss.dto;

import com.example.boss.enums.TaskStatus;
import com.example.boss.enums.TriggerType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Summary response for collection task list rows.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionTaskSummaryResponse {

    private Long id;

    private String taskNo;

    private TriggerType triggerType;

    private LocalDate taskDate;

    private TaskStatus status;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private Integer totalFetched;

    private Integer totalSaved;

    private String failureMessage;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
