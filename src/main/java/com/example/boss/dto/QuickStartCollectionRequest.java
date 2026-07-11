package com.example.boss.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Optional request body for one-click full-range collection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class QuickStartCollectionRequest {

    @Min(value = 1, message = "targetLimit must be at least 1")
    @Max(value = 1000, message = "targetLimit must be at most 1000")
    private Integer targetLimit;
}
