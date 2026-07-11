package com.example.boss.service.impl;

import com.example.boss.dto.GenerateLearningRecommendationRequest;
import com.example.boss.dto.LearningRecommendationQueryRequest;
import com.example.boss.dto.LearningRecommendationResponse;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.LearningRepository;
import com.example.boss.repository.PersonalSkillRepository;
import com.example.boss.repository.SkillRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for learning recommendation response contract boundaries.
 */
class LearningRecommendationServiceImplTests {

    private final SkillRepository skillRepository = mock(SkillRepository.class);

    private final PersonalSkillRepository personalSkillRepository = mock(PersonalSkillRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final LearningRepository learningRepository = mock(LearningRepository.class);

    private final LearningRecommendationServiceImpl service = new LearningRecommendationServiceImpl(
            skillRepository,
            personalSkillRepository,
            directionRepository,
            learningRepository);

    /**
     * Verifies stored recommendation rows are filtered and sanitized before API response mapping.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        JobDirectionEntity direction = direction();
        direction.setName(null);
        LearningRecommendationEntity valid = recommendation(startDate, endDate);
        valid.setSkillName(" Spring Boot ");
        valid.setNormalizedName(" spring_boot ");
        valid.setPriorityScore(null);
        valid.setMarketHeatScore(new BigDecimal("-1"));
        valid.setTrendGrowthScore(new BigDecimal("120"));
        valid.setPersonalGapScore(new BigDecimal("20.126"));
        valid.setSalarySignalScore(null);
        valid.setFoundationWeightScore(new BigDecimal("9.995"));
        valid.setCurrentLevel(-1);
        valid.setTargetLevel(9);
        valid.setEvidenceSummary(null);
        valid.setAiExplanation(" explanation ");
        LearningRecommendationEntity invalid = recommendation(startDate, endDate);
        invalid.setId(2L);
        invalid.setCategory("unknown");
        when(directionRepository.getById(1L)).thenReturn(direction);
        when(learningRepository.listRecommendations(1L, startDate, endDate)).thenReturn(List.of(valid, invalid));

        List<LearningRecommendationResponse> responses = service.list(LearningRecommendationQueryRequest.builder()
                .directionId(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getDirectionName()).isEmpty();
            assertThat(response.getSkillName()).isEqualTo("Spring Boot");
            assertThat(response.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(response.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(response.getPriorityScore()).isEqualByComparingTo("0.00");
            assertThat(response.getMarketHeatScore()).isEqualByComparingTo("0.00");
            assertThat(response.getTrendGrowthScore()).isEqualByComparingTo("100.00");
            assertThat(response.getPersonalGapScore()).isEqualByComparingTo("20.13");
            assertThat(response.getSalarySignalScore()).isEqualByComparingTo("0.00");
            assertThat(response.getFoundationWeightScore()).isEqualByComparingTo("10.00");
            assertThat(response.getCurrentLevel()).isZero();
            assertThat(response.getTargetLevel()).isEqualTo(5);
            assertThat(response.getEvidenceSummary()).isEmpty();
            assertThat(response.getAiExplanation()).isEqualTo("explanation");
        });
    }

    /**
     * Verifies generation ignores invalid statistic and personal-skill rows before scoring.
     */
    @Test
    void generateSkipsInvalidStatsAndPersonalSkillRows() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        LocalDate previousStartDate = LocalDate.of(2026, 6, 26);
        JobDirectionEntity direction = direction();
        DailySkillStatEntity validStat = stat(endDate, "Spring Boot", "spring_boot", SkillCategory.backend.name());
        DailySkillStatEntity invalidStat = stat(endDate, null, "missing", SkillCategory.backend.name());
        PersonalSkillProfileEntity invalidPersonalSkill = personalSkill(null, 1);
        PersonalSkillProfileEntity validPersonalSkill = personalSkill("spring_boot", 9);
        when(directionRepository.getById(1L)).thenReturn(direction);
        when(skillRepository.listStats(eq(1L), isNull(), eq(startDate), eq(endDate), isNull()))
                .thenReturn(List.of(validStat, invalidStat));
        when(skillRepository.listStats(eq(1L), isNull(), eq(previousStartDate), eq(endDate), isNull()))
                .thenReturn(List.of(validStat, invalidStat));
        when(personalSkillRepository.listPriorityEnabled()).thenReturn(List.of(invalidPersonalSkill, validPersonalSkill));
        doAnswer(invocation -> {
            LearningRecommendationEntity entity = invocation.getArgument(0);
            entity.setId(100L);
            return null;
        }).when(learningRepository).insertRecommendation(any(LearningRecommendationEntity.class));

        List<LearningRecommendationResponse> responses = service.generate(GenerateLearningRecommendationRequest.builder()
                .directionId(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getId()).isEqualTo(100L);
            assertThat(response.getSkillName()).isEqualTo("Spring Boot");
            assertThat(response.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(response.getCurrentLevel()).isEqualTo(5);
            assertThat(response.getTargetLevel()).isEqualTo(4);
        });
        verify(learningRepository, times(1)).insertRecommendation(any(LearningRecommendationEntity.class));
    }

    private LearningRecommendationEntity recommendation(LocalDate startDate, LocalDate endDate) {
        LearningRecommendationEntity entity = new LearningRecommendationEntity();
        entity.setId(1L);
        entity.setDirectionId(1L);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCategory(SkillCategory.backend.name());
        entity.setStatStartDate(startDate);
        entity.setStatEndDate(endDate);
        entity.setPriorityScore(new BigDecimal("80.00"));
        entity.setMarketHeatScore(new BigDecimal("70.00"));
        entity.setTrendGrowthScore(new BigDecimal("60.00"));
        entity.setPersonalGapScore(new BigDecimal("50.00"));
        entity.setSalarySignalScore(new BigDecimal("40.00"));
        entity.setFoundationWeightScore(new BigDecimal("30.00"));
        entity.setCurrentLevel(1);
        entity.setTargetLevel(4);
        entity.setEvidenceSummary("evidence");
        entity.setAiExplanation("explanation");
        entity.setGeneratedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }

    private DailySkillStatEntity stat(LocalDate statDate, String skillName, String normalizedName, String category) {
        DailySkillStatEntity entity = new DailySkillStatEntity();
        entity.setStatDate(statDate);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setJobCount(3);
        entity.setMentionCount(4);
        entity.setAvgSalaryMax(new BigDecimal("30000"));
        return entity;
    }

    private PersonalSkillProfileEntity personalSkill(String normalizedName, Integer currentLevel) {
        PersonalSkillProfileEntity entity = new PersonalSkillProfileEntity();
        entity.setNormalizedName(normalizedName);
        entity.setCurrentLevel(currentLevel);
        return entity;
    }

    private JobDirectionEntity direction() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(1L);
        entity.setName("Java Backend");
        return entity;
    }
}
