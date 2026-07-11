package com.example.boss.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Context passed to one platform collector for one task run and search condition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionContext {

    private Long taskId;

    private Long taskRunId;

    private String platformCode;

    private String directionCode;

    private String keyword;

    private String cityScope;

    private String cityName;

    private String experience;

    private String salaryRange;

    private Integer targetLimit;
}
