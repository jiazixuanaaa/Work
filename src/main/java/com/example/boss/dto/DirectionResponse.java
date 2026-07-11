package com.example.boss.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Frontend response item for a target job direction.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DirectionResponse {

    private Long id;

    private String code;

    private String name;

    private String description;

    private Boolean enabled;

    private Integer sortOrder;
}
