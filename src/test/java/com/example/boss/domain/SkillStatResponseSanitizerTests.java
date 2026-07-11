package com.example.boss.domain;

import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for skill statistic response sanitizing rules.
 */
class SkillStatResponseSanitizerTests {

    /**
     * Verifies only rows with response-required fields and valid category are accepted.
     */
    @Test
    void hasRequiredSkillFieldsRejectsInvalidRows() {
        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(validStat())).isTrue();

        DailySkillStatEntity missingName = validStat();
        missingName.setSkillName(" ");
        DailySkillStatEntity missingNormalizedName = validStat();
        missingNormalizedName.setNormalizedName(null);
        DailySkillStatEntity invalidCategory = validStat();
        invalidCategory.setCategory("unknown");
        DailySkillStatEntity missingDate = validStat();
        missingDate.setStatDate(null);

        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(missingName)).isFalse();
        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(missingNormalizedName)).isFalse();
        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(invalidCategory)).isFalse();
        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(missingDate)).isFalse();
        assertThat(SkillStatResponseSanitizer.hasRequiredSkillFields(null)).isFalse();
    }

    /**
     * Verifies category parsing is contract-safe.
     */
    @Test
    void parseCategoryReturnsNullForInvalidCategory() {
        assertThat(SkillStatResponseSanitizer.parseCategory(" backend ")).isEqualTo(SkillCategory.backend);
        assertThat(SkillStatResponseSanitizer.parseCategory("Backend")).isNull();
        assertThat(SkillStatResponseSanitizer.parseCategory("")).isNull();
        assertThat(SkillStatResponseSanitizer.parseCategory(null)).isNull();
    }

    /**
     * Verifies numeric response fields are clamped to valid ranges.
     */
    @Test
    void numericFieldsAreBoundedForResponses() {
        assertThat(SkillStatResponseSanitizer.nonNegativeCount(null)).isZero();
        assertThat(SkillStatResponseSanitizer.nonNegativeCount(-2)).isZero();
        assertThat(SkillStatResponseSanitizer.nonNegativeCount(3)).isEqualTo(3);

        assertThat(SkillStatResponseSanitizer.boundedConfidence(null)).isEqualByComparingTo("0.0000");
        assertThat(SkillStatResponseSanitizer.boundedConfidence(new BigDecimal("-0.5"))).isEqualByComparingTo("0.0000");
        assertThat(SkillStatResponseSanitizer.boundedConfidence(new BigDecimal("1.5"))).isEqualByComparingTo("1.0000");
        assertThat(SkillStatResponseSanitizer.boundedConfidence(new BigDecimal("0.87654"))).isEqualByComparingTo("0.8765");
    }

    private DailySkillStatEntity validStat() {
        DailySkillStatEntity entity = new DailySkillStatEntity();
        entity.setStatDate(LocalDate.of(2026, 7, 9));
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCategory(SkillCategory.backend.name());
        return entity;
    }
}
