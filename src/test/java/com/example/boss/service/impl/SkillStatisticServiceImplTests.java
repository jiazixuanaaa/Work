package com.example.boss.service.impl;

import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.repository.SkillRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for skill statistic generation boundaries.
 */
class SkillStatisticServiceImplTests {

    private final SkillRepository skillRepository = mock(SkillRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final PlatformRepository platformRepository = mock(PlatformRepository.class);

    private final SkillStatisticServiceImpl service = new SkillStatisticServiceImpl(
            skillRepository,
            directionRepository,
            platformRepository);

    /**
     * Verifies dirty snapshots and duplicate job rows do not break statistic generation.
     */
    @Test
    void generateDailyStatsSkipsDirtySnapshotsAndKeepsFirstDuplicateJob() {
        LocalDate statDate = LocalDate.of(2026, 7, 9);
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(2L);
        JobPostingSnapshotEntity validSnapshot = snapshot(11L, 101L);
        JobPostingSnapshotEntity missingIdSnapshot = snapshot(null, 102L);
        JobPostingSnapshotEntity missingJobSnapshot = snapshot(12L, null);
        JobPostingEntity firstJob = job(101L, 5L, "20000", "30000");
        JobPostingEntity duplicateJob = job(101L, 6L, "40000", "50000");
        JobPostingEntity missingIdJob = job(null, 5L, null, null);
        JobSkillEntity skill = skill(11L, " Spring Boot ", " spring_boot ", "backend", "1.5000");
        when(directionRepository.getById(2L)).thenReturn(direction);
        when(skillRepository.listSnapshots(2L, statDate))
                .thenReturn(List.of(validSnapshot, missingIdSnapshot, missingJobSnapshot));
        when(skillRepository.listJobsByIds(eq(Set.of(101L)))).thenReturn(List.of(firstJob, duplicateJob, missingIdJob));
        when(skillRepository.listSkillsBySnapshotIds(eq(Set.of(11L)))).thenReturn(List.of(skill));

        List<DailySkillStatEntity> stats = service.generateDailyStats(statDate, 2L, 0L);

        assertThat(stats).singleElement().satisfies(stat -> {
            assertThat(stat.getSkillName()).isEqualTo("Spring Boot");
            assertThat(stat.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(stat.getCategory()).isEqualTo("backend");
            assertThat(stat.getJobCount()).isEqualTo(1);
            assertThat(stat.getMentionCount()).isEqualTo(1);
            assertThat(stat.getAvgConfidence()).isEqualByComparingTo("1.0000");
            assertThat(stat.getAvgSalaryMin()).isEqualByComparingTo("20000.00");
            assertThat(stat.getAvgSalaryMax()).isEqualByComparingTo("30000.00");
        });
        verify(skillRepository).deleteStats(statDate, 2L, 0L);
        ArgumentCaptor<DailySkillStatEntity> statCaptor = ArgumentCaptor.forClass(DailySkillStatEntity.class);
        verify(skillRepository).insertStat(statCaptor.capture());
        assertThat(statCaptor.getValue().getNormalizedName()).isEqualTo("spring_boot");
    }

    /**
     * Verifies platform scoped generation excludes snapshots whose jobs belong to other platforms.
     */
    @Test
    void generateDailyStatsFiltersSnapshotsByPlatformScope() {
        LocalDate statDate = LocalDate.of(2026, 7, 9);
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(2L);
        JobPlatformEntity platform = new JobPlatformEntity();
        platform.setId(5L);
        JobPostingSnapshotEntity includedSnapshot = snapshot(11L, 101L);
        JobPostingSnapshotEntity excludedSnapshot = snapshot(12L, 102L);
        when(directionRepository.getById(2L)).thenReturn(direction);
        when(platformRepository.getById(5L)).thenReturn(platform);
        when(skillRepository.listSnapshots(2L, statDate)).thenReturn(List.of(includedSnapshot, excludedSnapshot));
        when(skillRepository.listJobsByIds(eq(Set.of(101L, 102L))))
                .thenReturn(List.of(job(101L, 5L, null, null), job(102L, 6L, null, null)));
        when(skillRepository.listSkillsBySnapshotIds(eq(Set.of(11L))))
                .thenReturn(List.of(skill(11L, "Redis", "redis", "middleware", "0.6000")));

        List<DailySkillStatEntity> stats = service.generateDailyStats(statDate, 2L, 5L);

        assertThat(stats).singleElement().satisfies(stat -> {
            assertThat(stat.getPlatformId()).isEqualTo(5L);
            assertThat(stat.getNormalizedName()).isEqualTo("redis");
        });
        verify(skillRepository).deleteStats(statDate, 2L, 5L);
    }

    private JobPostingSnapshotEntity snapshot(Long id, Long jobId) {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setId(id);
        entity.setJobId(jobId);
        return entity;
    }

    private JobPostingEntity job(Long id, Long platformId, String salaryMin, String salaryMax) {
        JobPostingEntity entity = new JobPostingEntity();
        entity.setId(id);
        entity.setPlatformId(platformId);
        entity.setSalaryMin(salaryMin == null ? null : new BigDecimal(salaryMin));
        entity.setSalaryMax(salaryMax == null ? null : new BigDecimal(salaryMax));
        return entity;
    }

    private JobSkillEntity skill(Long snapshotId,
                                 String skillName,
                                 String normalizedName,
                                 String category,
                                 String confidence) {
        JobSkillEntity entity = new JobSkillEntity();
        entity.setSnapshotId(snapshotId);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setConfidence(confidence == null ? null : new BigDecimal(confidence));
        return entity;
    }
}
