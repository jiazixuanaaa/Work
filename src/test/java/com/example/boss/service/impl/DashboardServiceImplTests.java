package com.example.boss.service.impl;

import com.example.boss.dto.DashboardOverviewResponse;
import com.example.boss.dto.DashboardQueryRequest;
import com.example.boss.dto.DirectionComparisonItemResponse;
import com.example.boss.dto.PlatformComparisonItemResponse;
import com.example.boss.entity.CollectionTaskEntity;
import com.example.boss.entity.CollectionTaskRunEntity;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.enums.TaskStatus;
import com.example.boss.repository.DashboardRepository;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.repository.SkillRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for dashboard response contract boundaries.
 */
class DashboardServiceImplTests {

    private final DashboardRepository dashboardRepository = mock(DashboardRepository.class);

    private final SkillRepository skillRepository = mock(SkillRepository.class);

    private final PlatformRepository platformRepository = mock(PlatformRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final DashboardServiceImpl service = new DashboardServiceImpl(
            dashboardRepository,
            skillRepository,
            platformRepository,
            directionRepository);

    /**
     * Verifies dashboard overview skips invalid statistic rows and sanitizes top skill numbers.
     */
    @Test
    void overviewSkipsInvalidStatsAndSanitizesTopSkills() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        DailySkillStatEntity valid = stat(endDate, "Spring Boot", "spring_boot", SkillCategory.backend.name());
        valid.setJobCount(-2);
        valid.setMentionCount(2);
        valid.setAvgConfidence(new BigDecimal("1.5"));
        DailySkillStatEntity invalid = stat(endDate, "Bad", "bad", "unknown");
        when(dashboardRepository.listSnapshots(isNull(), any(), any())).thenReturn(List.of());
        when(skillRepository.listAllPlatformStats(isNull(), eq(startDate), eq(endDate))).thenReturn(List.of(valid, invalid));
        when(dashboardRepository.countHighPriorityRecommendations(isNull(), eq(startDate), eq(endDate))).thenReturn(0L);

        DashboardOverviewResponse response = service.overview(DashboardQueryRequest.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(response.getLatestTaskStatus()).isEqualTo(TaskStatus.PENDING);
        assertThat(response.getSkillCount()).isEqualTo(1);
        assertThat(response.getTopSkills()).singleElement().satisfies(skill -> {
            assertThat(skill.getSkillName()).isEqualTo("Spring Boot");
            assertThat(skill.getJobCount()).isZero();
            assertThat(skill.getMentionCount()).isEqualTo(2);
            assertThat(skill.getAvgConfidence()).isEqualByComparingTo("1.0000");
        });
    }

    /**
     * Verifies dashboard overview falls back when the latest task has a dirty status value.
     */
    @Test
    void overviewFallsBackForInvalidLatestTaskStatus() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        CollectionTaskEntity latestTask = new CollectionTaskEntity();
        latestTask.setStatus("BROKEN");
        when(dashboardRepository.listSnapshots(isNull(), any(), any())).thenReturn(List.of());
        when(skillRepository.listAllPlatformStats(isNull(), eq(startDate), eq(endDate))).thenReturn(List.of());
        when(dashboardRepository.latestTask()).thenReturn(latestTask);
        when(dashboardRepository.countHighPriorityRecommendations(isNull(), eq(startDate), eq(endDate))).thenReturn(0L);

        DashboardOverviewResponse response = service.overview(DashboardQueryRequest.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(response.getLatestTaskStatus()).isEqualTo(TaskStatus.FAILED);
    }

    /**
     * Verifies platform comparison uses valid statistic rows and keeps missing platform names non-null.
     */
    @Test
    void platformComparisonSkipsInvalidStatsAndSanitizesPlatformName() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        DailySkillStatEntity valid = stat(endDate, "Spring Boot", "spring_boot", SkillCategory.backend.name());
        valid.setPlatformId(1L);
        valid.setAvgSalaryMax(new BigDecimal("25000"));
        DailySkillStatEntity invalid = stat(endDate, "Bad", "bad", "unknown");
        invalid.setPlatformId(2L);
        JobPlatformEntity platform = new JobPlatformEntity();
        platform.setId(1L);
        platform.setName(null);
        when(dashboardRepository.listSnapshots(eq(1L), eq(startDate), eq(endDate))).thenReturn(List.of());
        when(skillRepository.listPlatformStats(eq(1L), eq(startDate), eq(endDate))).thenReturn(List.of(valid, invalid));
        when(platformRepository.mapById()).thenReturn(Map.of(1L, platform));

        List<PlatformComparisonItemResponse> responses = service.platformComparison(DashboardQueryRequest.builder()
                .directionId(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(item -> {
            assertThat(item.getPlatformId()).isEqualTo(1L);
            assertThat(item.getPlatformName()).isEmpty();
            assertThat(item.getJobCount()).isZero();
            assertThat(item.getSkillCount()).isEqualTo(1);
            assertThat(item.getAvgSalaryMax()).isEqualByComparingTo("25000.00");
        });
    }

    /**
     * Verifies platform comparison ignores dirty snapshot and run rows that cannot be mapped to a platform.
     */
    @Test
    void platformComparisonSkipsSnapshotsAndRunsMissingRequiredIds() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        JobPostingSnapshotEntity validSnapshot = snapshot(1L, 11L, 101L, 1L);
        JobPostingSnapshotEntity missingJobSnapshot = snapshot(2L, null, 102L, 1L);
        JobPostingSnapshotEntity missingRunSnapshot = snapshot(3L, 12L, 103L, 1L);
        CollectionTaskRunEntity validRun = run(101L, 5L);
        CollectionTaskRunEntity missingIdRun = run(null, 6L);
        CollectionTaskRunEntity duplicateRun = run(101L, 7L);
        CollectionTaskRunEntity missingPlatformRun = run(103L, null);
        JobPlatformEntity platform = new JobPlatformEntity();
        platform.setId(5L);
        platform.setName("BOSS直聘");
        when(dashboardRepository.listSnapshots(eq(1L), eq(startDate), eq(endDate)))
                .thenReturn(List.of(validSnapshot, missingJobSnapshot, missingRunSnapshot));
        when(dashboardRepository.listTaskRunsByIds(eq(Set.of(101L, 103L))))
                .thenReturn(List.of(validRun, missingIdRun, duplicateRun, missingPlatformRun));
        when(skillRepository.listPlatformStats(eq(1L), eq(startDate), eq(endDate))).thenReturn(List.of());
        when(platformRepository.mapById()).thenReturn(Map.of(5L, platform));

        List<PlatformComparisonItemResponse> responses = service.platformComparison(DashboardQueryRequest.builder()
                .directionId(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(item -> {
            assertThat(item.getPlatformId()).isEqualTo(5L);
            assertThat(item.getPlatformName()).isEqualTo("BOSS直聘");
            assertThat(item.getJobCount()).isEqualTo(1);
            assertThat(item.getSkillCount()).isZero();
        });
    }

    /**
     * Verifies direction comparison skips snapshots that cannot be grouped by direction or job.
     */
    @Test
    void directionComparisonSkipsSnapshotsMissingDirectionOrJobId() {
        LocalDate startDate = LocalDate.of(2026, 7, 1);
        LocalDate endDate = LocalDate.of(2026, 7, 9);
        JobPostingSnapshotEntity validSnapshot = snapshot(1L, 11L, 101L, 2L);
        JobPostingSnapshotEntity missingDirectionSnapshot = snapshot(2L, 12L, 102L, null);
        JobPostingSnapshotEntity missingJobSnapshot = snapshot(3L, null, 103L, 2L);
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(2L);
        direction.setName("Java后端");
        when(dashboardRepository.listSnapshots(isNull(), eq(startDate), eq(endDate)))
                .thenReturn(List.of(validSnapshot, missingDirectionSnapshot, missingJobSnapshot));
        when(skillRepository.listAllPlatformStats(isNull(), eq(startDate), eq(endDate))).thenReturn(List.of());
        when(directionRepository.mapById()).thenReturn(Map.of(2L, direction));

        List<DirectionComparisonItemResponse> responses = service.directionComparison(DashboardQueryRequest.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build());

        assertThat(responses).singleElement().satisfies(item -> {
            assertThat(item.getDirectionId()).isEqualTo(2L);
            assertThat(item.getDirectionName()).isEqualTo("Java后端");
            assertThat(item.getJobCount()).isEqualTo(1);
            assertThat(item.getSkillCount()).isZero();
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

    private JobPostingSnapshotEntity snapshot(Long id, Long jobId, Long taskRunId, Long directionId) {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setId(id);
        entity.setJobId(jobId);
        entity.setTaskRunId(taskRunId);
        entity.setDirectionId(directionId);
        return entity;
    }

    private CollectionTaskRunEntity run(Long id, Long platformId) {
        CollectionTaskRunEntity entity = new CollectionTaskRunEntity();
        entity.setId(id);
        entity.setPlatformId(platformId);
        return entity;
    }
}
