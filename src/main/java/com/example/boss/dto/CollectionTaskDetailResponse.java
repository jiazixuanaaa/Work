package com.example.boss.dto;

import com.example.boss.enums.TaskStatus;
import com.example.boss.enums.TriggerType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detail response for a collection task and all run rows.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionTaskDetailResponse {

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

    private List<CollectionTaskRunResponse> runs;
}
