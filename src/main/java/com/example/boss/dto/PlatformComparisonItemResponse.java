package com.example.boss.dto;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dashboard comparison item for one recruiting platform.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PlatformComparisonItemResponse {

    private Long platformId;

    private String platformName;

    private Integer jobCount;

    private Integer skillCount;

    private BigDecimal avgSalaryMax;
}
