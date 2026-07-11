package com.example.boss.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for creating a manual collection task.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CreateCollectionTaskRequest {

    @NotNull(message = "directionIds is required")
    private List<Long> directionIds;

    @NotNull(message = "platformIds is required")
    private List<Long> platformIds;

    @Min(value = 1, message = "targetLimit must be at least 1")
    @Max(value = 1000, message = "targetLimit must be at most 1000")
    private Integer targetLimit;
}
