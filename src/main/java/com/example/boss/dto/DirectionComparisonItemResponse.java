package com.example.boss.dto;

import java.math.BigDecimal;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dashboard comparison item for one job direction.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DirectionComparisonItemResponse {

    private Long directionId;

    private String directionName;

    private Integer jobCount;

    private Integer skillCount;

    private BigDecimal avgSalaryMax;

    private List<String> topSkillNames;
}
