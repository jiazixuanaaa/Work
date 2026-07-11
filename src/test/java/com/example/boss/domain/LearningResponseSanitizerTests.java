package com.example.boss.domain;

import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.enums.LearningItemStatus;
import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for learning and personal skill response sanitizing rules.
 */
class LearningResponseSanitizerTests {

    /**
     * Verifies recommendation required-field checks reject rows that cannot satisfy the response contract.
     */
    @Test
    void recommendationRequiredFieldsRejectInvalidRows() {
        assertThat(LearningResponseSanitizer.hasRequiredRecommendationFields(validRecommendation())).isTrue();

        LearningRecommendationEntity missingSkillName = validRecommendation();
        missingSkillName.setSkillName(" ");
        LearningRecommendationEntity invalidCategory = validRecommendation();
        invalidCategory.setCategory("unknown");
        LearningRecommendationEntity missingGeneratedAt = validRecommendation();
        missingGeneratedAt.setGeneratedAt(null);

        assertThat(LearningResponseSanitizer.hasRequiredRecommendationFields(missingSkillName)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredRecommendationFields(invalidCategory)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredRecommendationFields(missingGeneratedAt)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredRecommendationFields(null)).isFalse();
    }

    /**
     * Verifies learning plan required-field checks reject invalid week and status values.
     */
    @Test
    void planItemRequiredFieldsRejectInvalidRows() {
        assertThat(LearningResponseSanitizer.hasRequiredPlanItemFields(validPlanItem())).isTrue();

        LearningPlanItemEntity invalidWeek = validPlanItem();
        invalidWeek.setWeekNo(13);
        LearningPlanItemEntity invalidStatus = validPlanItem();
        invalidStatus.setStatus("unknown");
        LearningPlanItemEntity missingDate = validPlanItem();
        missingDate.setPlannedStartDate(null);

        assertThat(LearningResponseSanitizer.hasRequiredPlanItemFields(invalidWeek)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPlanItemFields(invalidStatus)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPlanItemFields(missingDate)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPlanItemFields(null)).isFalse();
    }

    /**
     * Verifies personal skill required-field checks reject invalid identity and category values.
     */
    @Test
    void personalSkillRequiredFieldsRejectInvalidRows() {
        assertThat(LearningResponseSanitizer.hasRequiredPersonalSkillFields(validPersonalSkill())).isTrue();

        PersonalSkillProfileEntity missingName = validPersonalSkill();
        missingName.setSkillName(null);
        PersonalSkillProfileEntity invalidCategory = validPersonalSkill();
        invalidCategory.setCategory("unknown");
        PersonalSkillProfileEntity missingUpdatedAt = validPersonalSkill();
        missingUpdatedAt.setUpdatedAt(null);

        assertThat(LearningResponseSanitizer.hasRequiredPersonalSkillFields(missingName)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPersonalSkillFields(invalidCategory)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPersonalSkillFields(missingUpdatedAt)).isFalse();
        assertThat(LearningResponseSanitizer.hasRequiredPersonalSkillFields(null)).isFalse();
    }

    /**
     * Verifies response boundary helpers clamp scores and levels to public contract ranges.
     */
    @Test
    void responseBoundariesAreClamped() {
        assertThat(LearningResponseSanitizer.parseSkillCategory(" backend ")).isEqualTo(SkillCategory.backend);
        assertThat(LearningResponseSanitizer.parseSkillCategory("Backend")).isNull();
        assertThat(LearningResponseSanitizer.parseLearningItemStatus(" DONE ")).isEqualTo(LearningItemStatus.DONE);
        assertThat(LearningResponseSanitizer.parseLearningItemStatus("done")).isNull();

        assertThat(LearningResponseSanitizer.boundedLevel(null)).isZero();
        assertThat(LearningResponseSanitizer.boundedLevel(-1)).isZero();
        assertThat(LearningResponseSanitizer.boundedLevel(7)).isEqualTo(5);

        assertThat(LearningResponseSanitizer.boundedScore(null)).isEqualByComparingTo("0.00");
        assertThat(LearningResponseSanitizer.boundedScore(new BigDecimal("-1"))).isEqualByComparingTo("0.00");
        assertThat(LearningResponseSanitizer.boundedScore(new BigDecimal("120.126"))).isEqualByComparingTo("100.00");
        assertThat(LearningResponseSanitizer.boundedScore(new BigDecimal("99.995"))).isEqualByComparingTo("100.00");

        assertThat(LearningResponseSanitizer.falseWhenNull(null)).isFalse();
        assertThat(LearningResponseSanitizer.textOrEmpty(" value ")).isEqualTo("value");
        assertThat(LearningResponseSanitizer.textOrEmpty(null)).isEmpty();
    }

    private LearningRecommendationEntity validRecommendation() {
        LearningRecommendationEntity entity = new LearningRecommendationEntity();
        entity.setId(1L);
        entity.setDirectionId(1L);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCategory(SkillCategory.backend.name());
        entity.setStatStartDate(LocalDate.of(2026, 7, 1));
        entity.setStatEndDate(LocalDate.of(2026, 7, 9));
        entity.setGeneratedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }

    private LearningPlanItemEntity validPlanItem() {
        LearningPlanItemEntity entity = new LearningPlanItemEntity();
        entity.setId(1L);
        entity.setDirectionId(1L);
        entity.setWeekNo(1);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setStatus(LearningItemStatus.NOT_STARTED.name());
        entity.setPlannedStartDate(LocalDate.of(2026, 7, 13));
        entity.setPlannedEndDate(LocalDate.of(2026, 7, 19));
        return entity;
    }

    private PersonalSkillProfileEntity validPersonalSkill() {
        PersonalSkillProfileEntity entity = new PersonalSkillProfileEntity();
        entity.setId(1L);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCategory(SkillCategory.backend.name());
        entity.setUpdatedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }
}
