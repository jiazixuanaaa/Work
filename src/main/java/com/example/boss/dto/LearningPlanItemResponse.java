package com.example.boss.dto;

import com.example.boss.enums.LearningItemStatus;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for one learning plan entry.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LearningPlanItemResponse {

    private Long id;

    private Long recommendationId;

    private Long directionId;

    private String directionName;

    private Integer weekNo;

    private String skillName;

    private String normalizedName;

    private Integer currentLevel;

    private Integer targetLevel;

    private String learningGoal;

    private String practiceTask;

    private String acceptanceCriteria;

    private LearningItemStatus status;

    private LocalDate plannedStartDate;

    private LocalDate plannedEndDate;
}
