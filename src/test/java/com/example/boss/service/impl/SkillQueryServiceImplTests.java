package com.example.boss.service.impl;

import com.example.boss.dto.SkillRankingItemResponse;
import com.example.boss.dto.SkillRankingQueryRequest;
import com.example.boss.dto.SkillTrendQueryRequest;
import com.example.boss.dto.SkillTrendSeriesResponse;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.repository.SkillRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for skill query response contract boundaries.
 */
class SkillQueryServiceImplTests {

    private final SkillRepository skillRepository = mock(SkillRepository.class);

    private final SkillQueryServiceImpl service = new SkillQueryServiceImpl(skillRepository);

    /**
     * Verifies ranking skips invalid statistic rows and clamps response numeric fields.
     */
    @Test
    void rankingSkipsInvalidStatsAndSanitizesNumbers() {
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        DailySkillStatEntity valid = stat(endDate, "Spring Boot", "spring_boot", SkillCategory.backend.name());
        valid.setJobCount(-3);
        valid.setMentionCount(2);
        valid.setAvgConfidence(new BigDecimal("1.5"));
        DailySkillStatEntity invalid = stat(endDate, null, "bad_skill", SkillCategory.backend.name());
        when(skillRepository.listStats(eq(1L), isNull(), any(), any(), isNull())).thenReturn(List.of(valid, invalid));

        List<SkillRankingItemResponse> responses = service.ranking(SkillRankingQueryRequest.builder()
                .directionId(1L)
                .startDate(endDate.minusDays(6))
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getSkillName()).isEqualTo("Spring Boot");
            assertThat(response.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(response.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(response.getJobCount()).isZero();
            assertThat(response.getMentionCount()).isEqualTo(2);
            assertThat(response.getAvgConfidence()).isEqualByComparingTo("1.0000");
        });
    }

    /**
     * Verifies trend series skips invalid statistic rows and keeps missing date points at zero.
     */
    @Test
    void trendsSkipsInvalidStatsAndSanitizesPoints() {
        LocalDate startDate = LocalDate.of(2026, 7, 8);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        DailySkillStatEntity valid = stat(startDate, "Spring Boot", "spring_boot", SkillCategory.backend.name());
        valid.setJobCount(4);
        valid.setMentionCount(-1);
        DailySkillStatEntity invalid = stat(startDate, "Bad", "bad", "unknown");
        when(skillRepository.listStatsByNormalizedNames(eq(1L), isNull(), eq(startDate), eq(endDate), any()))
                .thenReturn(List.of(valid, invalid));

        List<SkillTrendSeriesResponse> responses = service.trends(SkillTrendQueryRequest.builder()
                .directionId(1L)
                .skillNames(List.of("Spring Boot"))
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(series -> {
            assertThat(series.getSkillName()).isEqualTo("Spring Boot");
            assertThat(series.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(series.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(series.getPoints()).hasSize(2);
            assertThat(series.getPoints().get(0).getJobCount()).isEqualTo(4);
            assertThat(series.getPoints().get(0).getMentionCount()).isZero();
            assertThat(series.getPoints().get(1).getJobCount()).isZero();
            assertThat(series.getPoints().get(1).getMentionCount()).isZero();
        });
    }

    private DailySkillStatEntity stat(LocalDate statDate, String skillName, String normalizedName, String category) {
        DailySkillStatEntity entity = new DailySkillStatEntity();
        entity.setStatDate(statDate);
        entity.setDirectionId(1L);
        entity.setPlatformId(0L);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setJobCount(1);
        entity.setMentionCount(1);
        entity.setAvgConfidence(new BigDecimal("0.8000"));
        return entity;
    }
}
