package com.example.boss.domain;

import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for skill statistic aggregation rules.
 */
class SkillStatisticAggregatorTests {

    /**
     * Verifies aggregation counts unique jobs, all mentions, average confidence, and salary once per job.
     */
    @Test
    void aggregatesUniqueJobsMentionsConfidenceAndSalary() {
        LocalDate statDate = LocalDate.of(2026, 4, 1);
        JobPostingEntity firstJob = job(1L, 1L, "20000", "30000");
        JobPostingEntity secondJob = job(2L, 1L, "30000", "40000");
        JobPostingSnapshotEntity firstSnapshot = snapshot(11L, firstJob.getId());
        JobPostingSnapshotEntity secondSnapshot = snapshot(12L, secondJob.getId());

        List<DailySkillStatEntity> stats = SkillStatisticAggregator.aggregate(
                statDate,
                2L,
                0L,
                List.of(
                        skill(firstSnapshot.getId(), "Spring", "spring", "backend", "0.9000"),
                        skill(firstSnapshot.getId(), "Spring", "spring", "backend", "0.7000"),
                        skill(secondSnapshot.getId(), "Spring", "spring", "backend", "0.8000"),
                        skill(firstSnapshot.getId(), "Redis", "redis", "middleware", "0.6000")),
                Map.of(firstSnapshot.getId(), firstSnapshot, secondSnapshot.getId(), secondSnapshot),
                Map.of(firstJob.getId(), firstJob, secondJob.getId(), secondJob));

        assertThat(stats).hasSize(2);
        DailySkillStatEntity spring = stats.get(0);
        assertThat(spring.getStatDate()).isEqualTo(statDate);
        assertThat(spring.getDirectionId()).isEqualTo(2L);
        assertThat(spring.getPlatformId()).isEqualTo(0L);
        assertThat(spring.getNormalizedName()).isEqualTo("spring");
        assertThat(spring.getJobCount()).isEqualTo(2);
        assertThat(spring.getMentionCount()).isEqualTo(3);
        assertThat(spring.getAvgConfidence()).isEqualByComparingTo("0.8000");
        assertThat(spring.getAvgSalaryMin()).isEqualByComparingTo("25000.00");
        assertThat(spring.getAvgSalaryMax()).isEqualByComparingTo("35000.00");
        assertThat(spring.getRankNo()).isEqualTo(1);

        DailySkillStatEntity redis = stats.get(1);
        assertThat(redis.getNormalizedName()).isEqualTo("redis");
        assertThat(redis.getJobCount()).isEqualTo(1);
        assertThat(redis.getMentionCount()).isEqualTo(1);
        assertThat(redis.getRankNo()).isEqualTo(2);
    }

    /**
     * Verifies ranking order uses job count, mention count, then normalized name.
     */
    @Test
    void ordersByJobCountMentionCountAndNormalizedName() {
        JobPostingEntity firstJob = job(1L, 1L, null, null);
        JobPostingEntity secondJob = job(2L, 1L, null, null);
        JobPostingSnapshotEntity firstSnapshot = snapshot(11L, firstJob.getId());
        JobPostingSnapshotEntity secondSnapshot = snapshot(12L, secondJob.getId());

        List<DailySkillStatEntity> stats = SkillStatisticAggregator.aggregate(
                LocalDate.of(2026, 4, 2),
                2L,
                0L,
                List.of(
                        skill(firstSnapshot.getId(), "Beta", "beta", "backend", "0.9000"),
                        skill(firstSnapshot.getId(), "Beta", "beta", "backend", "0.8000"),
                        skill(firstSnapshot.getId(), "Alpha", "alpha", "backend", "0.9000"),
                        skill(secondSnapshot.getId(), "Alpha", "alpha", "backend", "0.9000"),
                        skill(secondSnapshot.getId(), "Gamma", "gamma", "backend", "0.8000"),
                        skill(secondSnapshot.getId(), "Gamma", "gamma", "backend", "0.7000"),
                        skill(secondSnapshot.getId(), "Delta", "delta", "backend", "0.6000")),
                Map.of(firstSnapshot.getId(), firstSnapshot, secondSnapshot.getId(), secondSnapshot),
                Map.of(firstJob.getId(), firstJob, secondJob.getId(), secondJob));

        assertThat(stats)
                .extracting(DailySkillStatEntity::getNormalizedName)
                .containsExactly("alpha", "beta", "gamma", "delta");
        assertThat(stats)
                .extracting(DailySkillStatEntity::getRankNo)
                .containsExactly(1, 2, 3, 4);
    }

    /**
     * Verifies orphan skill rows do not enter statistics.
     */
    @Test
    void ignoresSkillsWithoutSnapshotOrJob() {
        JobPostingEntity job = job(1L, 1L, "20000", "30000");
        JobPostingSnapshotEntity validSnapshot = snapshot(11L, job.getId());
        JobPostingSnapshotEntity orphanSnapshot = snapshot(12L, 999L);

        List<DailySkillStatEntity> stats = SkillStatisticAggregator.aggregate(
                LocalDate.of(2026, 4, 3),
                2L,
                0L,
                List.of(
                        skill(999L, "Missing Snapshot", "missing_snapshot", "backend", "0.9000"),
                        skill(orphanSnapshot.getId(), "Missing Job", "missing_job", "backend", "0.9000"),
                        skill(validSnapshot.getId(), "Valid", "valid", "backend", null)),
                Map.of(validSnapshot.getId(), validSnapshot, orphanSnapshot.getId(), orphanSnapshot),
                Map.of(job.getId(), job));

        assertThat(stats).hasSize(1);
        assertThat(stats.get(0).getNormalizedName()).isEqualTo("valid");
        assertThat(stats.get(0).getAvgConfidence()).isEqualByComparingTo("0.0000");
    }

    /**
     * Verifies dirty skill rows are skipped and valid skill fields are normalized before persistence.
     */
    @Test
    void skipsDirtySkillsAndBoundsConfidence() {
        JobPostingEntity job = job(1L, 1L, null, null);
        JobPostingSnapshotEntity snapshot = snapshot(11L, job.getId());

        List<DailySkillStatEntity> stats = SkillStatisticAggregator.aggregate(
                LocalDate.of(2026, 4, 4),
                2L,
                0L,
                Arrays.asList(
                        null,
                        skill(null, "Missing Snapshot", "missing_snapshot", "backend", "0.9000"),
                        skill(snapshot.getId(), "Blank Name", " ", "backend", "0.9000"),
                        skill(snapshot.getId(), "Invalid Category", "invalid_category", "unknown", "0.9000"),
                        skill(snapshot.getId(), " Spring ", " spring ", "backend", "1.5000"),
                        skill(snapshot.getId(), "Spring", "spring", "backend", "-1.0000")),
                Map.of(snapshot.getId(), snapshot),
                Map.of(job.getId(), job));

        assertThat(stats).singleElement().satisfies(stat -> {
            assertThat(stat.getSkillName()).isEqualTo("Spring");
            assertThat(stat.getNormalizedName()).isEqualTo("spring");
            assertThat(stat.getCategory()).isEqualTo("backend");
            assertThat(stat.getMentionCount()).isEqualTo(2);
            assertThat(stat.getAvgConfidence()).isEqualByComparingTo("0.5000");
        });
    }

    /**
     * Verifies empty inputs produce no statistic rows.
     */
    @Test
    void emptySkillsAggregateToEmptyStats() {
        assertThat(SkillStatisticAggregator.aggregate(
                LocalDate.of(2026, 4, 4),
                2L,
                0L,
                List.of(),
                Map.of(),
                Map.of())).isEmpty();
    }

    /**
     * Creates a test job entity.
     *
     * @param id job id
     * @param platformId platform id
     * @param salaryMin minimum salary text
     * @param salaryMax maximum salary text
     * @return job entity
     */
    private JobPostingEntity job(Long id, Long platformId, String salaryMin, String salaryMax) {
        JobPostingEntity entity = new JobPostingEntity();
        entity.setId(id);
        entity.setPlatformId(platformId);
        entity.setSalaryMin(salaryMin == null ? null : new BigDecimal(salaryMin));
        entity.setSalaryMax(salaryMax == null ? null : new BigDecimal(salaryMax));
        return entity;
    }

    /**
     * Creates a test snapshot entity.
     *
     * @param id snapshot id
     * @param jobId source job id
     * @return snapshot entity
     */
    private JobPostingSnapshotEntity snapshot(Long id, Long jobId) {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setId(id);
        entity.setJobId(jobId);
        return entity;
    }

    /**
     * Creates a test extracted skill entity.
     *
     * @param snapshotId source snapshot id
     * @param skillName display skill name
     * @param normalizedName normalized skill name
     * @param category skill category
     * @param confidence confidence text
     * @return extracted skill entity
     */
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
