package com.example.boss.domain;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Validated skill item ready to be written into job skill storage.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SanitizedExtractedSkill {

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private BigDecimal confidence;

    private String evidence;
}
