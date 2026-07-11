package com.example.boss.dto;

import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Frontend response item for a search condition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SearchConditionResponse {

    private Long id;

    private Long directionId;

    private String directionName;

    private String keyword;

    private String cityScope;

    private String cityName;

    private String experience;

    private String salaryRange;

    private Boolean enabled;

    private LocalDateTime updatedAt;
}
