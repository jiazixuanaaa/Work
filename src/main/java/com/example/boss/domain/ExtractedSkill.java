package com.example.boss.domain;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One skill item extracted from a job snapshot by the LLM.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ExtractedSkill {

    private String name;

    private SkillCategory category;

    private BigDecimal confidence;

    private String evidence;
}
