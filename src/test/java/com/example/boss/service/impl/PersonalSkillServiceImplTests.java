package com.example.boss.service.impl;

import com.example.boss.dto.PersonalSkillQueryRequest;
import com.example.boss.dto.PersonalSkillResponse;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.repository.PersonalSkillRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for personal skill response contract boundaries.
 */
class PersonalSkillServiceImplTests {

    private final PersonalSkillRepository personalSkillRepository = mock(PersonalSkillRepository.class);

    private final PersonalSkillServiceImpl service = new PersonalSkillServiceImpl(personalSkillRepository);

    /**
     * Verifies stored personal skill rows are filtered and sanitized before API response mapping.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        PersonalSkillProfileEntity valid = personalSkill();
        valid.setSkillName(" Spring Boot ");
        valid.setNormalizedName(" spring_boot ");
        valid.setCurrentLevel(-1);
        valid.setTargetLevel(8);
        valid.setPriorityEnabled(null);
        valid.setNote(null);
        PersonalSkillProfileEntity invalid = personalSkill();
        invalid.setId(2L);
        invalid.setCategory("unknown");
        when(personalSkillRepository.list(null, null)).thenReturn(List.of(valid, invalid));

        List<PersonalSkillResponse> responses = service.list(PersonalSkillQueryRequest.builder().build());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getSkillName()).isEqualTo("Spring Boot");
            assertThat(response.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(response.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(response.getCurrentLevel()).isZero();
            assertThat(response.getTargetLevel()).isEqualTo(5);
            assertThat(response.getPriorityEnabled()).isFalse();
            assertThat(response.getNote()).isEmpty();
        });
    }

    private PersonalSkillProfileEntity personalSkill() {
        PersonalSkillProfileEntity entity = new PersonalSkillProfileEntity();
        entity.setId(1L);
        entity.setSkillId(10L);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCategory(SkillCategory.backend.name());
        entity.setCurrentLevel(1);
        entity.setTargetLevel(4);
        entity.setPriorityEnabled(Boolean.TRUE);
        entity.setNote("note");
        entity.setUpdatedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }
}
