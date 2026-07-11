package com.example.boss.dto;

import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for generating learning recommendations from skill statistics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class GenerateLearningRecommendationRequest {

    private Long directionId;

    private LocalDate startDate;

    private LocalDate endDate;
}
