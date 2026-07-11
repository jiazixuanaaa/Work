package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for one extracted job skill.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class JobSkillResponse {

    private Long id;

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private BigDecimal confidence;

    private String evidence;

    private String source;
}
