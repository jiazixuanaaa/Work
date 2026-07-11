package com.example.boss.dto;

import com.example.boss.enums.CityScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for creating or updating a search condition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SearchConditionRequest {

    @NotNull(message = "directionId is required")
    private Long directionId;

    @NotBlank(message = "keyword is required")
    @Size(max = 100, message = "keyword length must be at most 100")
    private String keyword;

    @NotNull(message = "cityScope is required")
    private CityScope cityScope;

    @Size(max = 64, message = "cityName length must be at most 64")
    private String cityName;

    @Size(max = 64, message = "experience length must be at most 64")
    private String experience;

    @Size(max = 64, message = "salaryRange length must be at most 64")
    private String salaryRange;

    @NotNull(message = "enabled is required")
    private Boolean enabled;
}
