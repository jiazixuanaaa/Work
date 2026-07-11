package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Query parameters for personal skill profiles.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PersonalSkillQueryRequest {

    private SkillCategory category;

    private String keyword;
}
