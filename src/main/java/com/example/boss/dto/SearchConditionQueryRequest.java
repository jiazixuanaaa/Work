package com.example.boss.dto;

import lombok.Data;

/**
 * Query parameters for listing search conditions.
 */
@Data
public class SearchConditionQueryRequest {

    private Long directionId;

    private Boolean enabled;
}
