package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for creating or updating a personal skill profile.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PersonalSkillRequest {

    @NotBlank(message = "skillName is required")
    @Size(max = 100, message = "skillName length must be at most 100")
    private String skillName;

    @NotNull(message = "category is required")
    private SkillCategory category;

    @NotNull(message = "currentLevel is required")
    @Min(value = 0, message = "currentLevel must be at least 0")
    @Max(value = 5, message = "currentLevel must be at most 5")
    private Integer currentLevel;

    @NotNull(message = "targetLevel is required")
    @Min(value = 0, message = "targetLevel must be at least 0")
    @Max(value = 5, message = "targetLevel must be at most 5")
    private Integer targetLevel;

    @NotNull(message = "priorityEnabled is required")
    private Boolean priorityEnabled;

    @Size(max = 1000, message = "note length must be at most 1000")
    private String note;
}
