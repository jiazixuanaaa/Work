package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for one personal skill profile.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PersonalSkillResponse {

    private Long id;

    private Long skillId;

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private Integer currentLevel;

    private Integer targetLevel;

    private Boolean priorityEnabled;

    private String note;

    private LocalDateTime updatedAt;
}
