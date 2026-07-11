package com.example.boss.domain;

import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for LLM skill extraction result sanitization rules.
 */
class SkillExtractionResultSanitizerTests {

    /**
     * Verifies invalid skill items are skipped and duplicate normalized names keep the first item.
     */
    @Test
    void skipsInvalidSkillsAndDeduplicatesByNormalizedName() {
        SkillExtractionResult result = SkillExtractionResult.builder()
                .skills(List.of(
                        skill(" Spring Boot ", SkillCategory.backend, "0.9500", " evidence "),
                        skill("spring-boot", SkillCategory.backend, "0.8000", "duplicate"),
                        skill(" ", SkillCategory.backend, "0.7000", "blank"),
                        skill("Redis", null, "0.9000", "missing category")))
                .build();

        List<SanitizedExtractedSkill> sanitizedSkills = SkillExtractionResultSanitizer.sanitize(result);

        assertThat(sanitizedSkills).hasSize(1);
        SanitizedExtractedSkill springBoot = sanitizedSkills.get(0);
        assertThat(springBoot.getSkillName()).isEqualTo("Spring Boot");
        assertThat(springBoot.getNormalizedName()).isEqualTo("spring_boot");
        assertThat(springBoot.getCategory()).isEqualTo(SkillCategory.backend);
        assertThat(springBoot.getConfidence()).isEqualByComparingTo("0.9500");
        assertThat(springBoot.getEvidence()).isEqualTo("evidence");
    }

    /**
     * Verifies confidence values are kept inside database-safe 0-1 bounds.
     */
    @Test
    void clampsConfidenceToValidRangeAndScale() {
        SkillExtractionResult result = SkillExtractionResult.builder()
                .skills(List.of(
                        skill("Negative", SkillCategory.backend, "-0.1000", ""),
                        skill("Too High", SkillCategory.backend, "1.5000", ""),
                        skill("Missing Confidence", SkillCategory.backend, null, ""),
                        skill("Rounded", SkillCategory.backend, "0.95678", "")))
                .build();

        List<SanitizedExtractedSkill> sanitizedSkills = SkillExtractionResultSanitizer.sanitize(result);

        assertThat(sanitizedSkills)
                .extracting(SanitizedExtractedSkill::getConfidence)
                .containsExactly(
                        new BigDecimal("0.0000"),
                        new BigDecimal("1.0000"),
                        new BigDecimal("0.0000"),
                        new BigDecimal("0.9568"));
    }

    /**
     * Verifies long text fields are trimmed to the database column limits.
     */
    @Test
    void truncatesLongNamesAndEvidenceToDatabaseLimits() {
        String longName = "A".repeat(120);
        String longEvidence = "B".repeat(1200);

        List<SanitizedExtractedSkill> sanitizedSkills = SkillExtractionResultSanitizer.sanitize(
                SkillExtractionResult.builder()
                        .skills(List.of(skill(longName, SkillCategory.foundation, "0.9000", longEvidence)))
                        .build());

        assertThat(sanitizedSkills).hasSize(1);
        assertThat(sanitizedSkills.get(0).getSkillName()).hasSize(100);
        assertThat(sanitizedSkills.get(0).getNormalizedName()).hasSize(100);
        assertThat(sanitizedSkills.get(0).getEvidence()).hasSize(1000);
    }

    /**
     * Verifies null or empty extraction results produce no skill rows.
     */
    @Test
    void nullAndEmptyResultsBecomeEmptySkillList() {
        assertThat(SkillExtractionResultSanitizer.sanitize(null)).isEmpty();
        assertThat(SkillExtractionResultSanitizer.sanitize(SkillExtractionResult.builder().skills(null).build()))
                .isEmpty();
    }

    private ExtractedSkill skill(String name, SkillCategory category, String confidence, String evidence) {
        return ExtractedSkill.builder()
                .name(name)
                .category(category)
                .confidence(confidence == null ? null : new BigDecimal(confidence))
                .evidence(evidence)
                .build();
    }
}
