package com.example.boss.domain;

import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Aggregates extracted job skills into daily skill statistic rows.
 */
public final class SkillStatisticAggregator {

    /**
     * Prevents instantiation.
     */
    private SkillStatisticAggregator() {
    }

    /**
     * Aggregates extracted skill rows into ordered daily statistic entities.
     *
     * @param statDate statistic date
     * @param directionId job direction id
     * @param platformId statistic platform id, where 0 means all platforms
     * @param skills extracted skill rows in the statistic scope
     * @param snapshotById snapshots keyed by snapshot id
     * @param jobById jobs keyed by job id
     * @return ordered statistic rows with rank numbers
     */
    public static List<DailySkillStatEntity> aggregate(LocalDate statDate,
                                                       Long directionId,
                                                       Long platformId,
                                                       List<JobSkillEntity> skills,
                                                       Map<Long, JobPostingSnapshotEntity> snapshotById,
                                                       Map<Long, JobPostingEntity> jobById) {
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        Map<Long, JobPostingSnapshotEntity> scopedSnapshotById = snapshotById == null ? Map.of() : snapshotById;
        Map<Long, JobPostingEntity> scopedJobById = jobById == null ? Map.of() : jobById;
        Map<String, SkillStatAggregate> aggregateBySkill = new LinkedHashMap<>();
        for (JobSkillEntity skill : skills) {
            if (!isValidSkill(skill)) {
                continue;
            }
            JobPostingSnapshotEntity snapshot = scopedSnapshotById.get(skill.getSnapshotId());
            if (snapshot == null) {
                continue;
            }
            JobPostingEntity job = scopedJobById.get(snapshot.getJobId());
            if (job == null) {
                continue;
            }
            SkillStatAggregate aggregate = aggregateBySkill.computeIfAbsent(
                    requiredText(skill.getNormalizedName()),
                    ignored -> new SkillStatAggregate(skill));
            aggregate.add(skill, job);
        }

        List<SkillStatAggregate> orderedAggregates = aggregateBySkill.values()
                .stream()
                .sorted(Comparator.comparing(SkillStatAggregate::jobCount).reversed()
                        .thenComparing(Comparator.comparing(SkillStatAggregate::getMentionCount).reversed())
                        .thenComparing(SkillStatAggregate::getNormalizedName))
                .toList();
        LocalDateTime now = LocalDateTime.now();
        List<DailySkillStatEntity> stats = new ArrayList<>();
        for (int index = 0; index < orderedAggregates.size(); index++) {
            stats.add(orderedAggregates.get(index).toEntity(statDate, directionId, platformId, index + 1, now));
        }
        return stats;
    }

    /**
     * Checks whether one extracted skill row can enter statistic generation.
     *
     * @param skill extracted skill row
     * @return true when the row has the required join and skill fields
     */
    private static boolean isValidSkill(JobSkillEntity skill) {
        return skill != null
                && skill.getSnapshotId() != null
                && hasText(skill.getSkillName())
                && hasText(skill.getNormalizedName())
                && SkillStatResponseSanitizer.parseCategory(skill.getCategory()) != null;
    }

    private static String requiredText(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * Mutable aggregate for one skill in a statistic scope.
     */
    private static final class SkillStatAggregate {

        private final String skillName;

        private final String normalizedName;

        private final String category;

        private final Set<Long> jobIds = new HashSet<>();

        private final Map<Long, BigDecimal> salaryMinByJob = new HashMap<>();

        private final Map<Long, BigDecimal> salaryMaxByJob = new HashMap<>();

        private BigDecimal confidenceSum = BigDecimal.ZERO;

        private int mentionCount;

        /**
         * Creates an aggregate from the first skill row.
         *
         * @param firstSkill first extracted skill row
         */
        private SkillStatAggregate(JobSkillEntity firstSkill) {
            this.skillName = requiredText(firstSkill.getSkillName());
            this.normalizedName = requiredText(firstSkill.getNormalizedName());
            this.category = SkillStatResponseSanitizer.parseCategory(firstSkill.getCategory()).name();
        }

        /**
         * Adds one extracted skill mention and its source job.
         *
         * @param skill extracted skill row
         * @param job source job
         */
        private void add(JobSkillEntity skill, JobPostingEntity job) {
            mentionCount++;
            confidenceSum = confidenceSum.add(SkillStatResponseSanitizer.boundedConfidence(skill.getConfidence()));
            jobIds.add(job.getId());
            if (job.getSalaryMin() != null) {
                salaryMinByJob.putIfAbsent(job.getId(), job.getSalaryMin());
            }
            if (job.getSalaryMax() != null) {
                salaryMaxByJob.putIfAbsent(job.getId(), job.getSalaryMax());
            }
        }

        /**
         * Counts unique jobs mentioning the skill.
         *
         * @return unique job count
         */
        private int jobCount() {
            return jobIds.size();
        }

        /**
         * Gets total mention count.
         *
         * @return mention count
         */
        private Integer getMentionCount() {
            return mentionCount;
        }

        /**
         * Gets normalized skill name.
         *
         * @return normalized skill name
         */
        private String getNormalizedName() {
            return normalizedName;
        }

        /**
         * Converts the aggregate into a persisted statistic entity.
         *
         * @param statDate statistic date
         * @param directionId job direction id
         * @param platformId statistic platform id
         * @param rankNo rank number in the current scope
         * @param createdAt creation time
         * @return statistic entity
         */
        private DailySkillStatEntity toEntity(LocalDate statDate,
                                              Long directionId,
                                              Long platformId,
                                              int rankNo,
                                              LocalDateTime createdAt) {
            DailySkillStatEntity entity = new DailySkillStatEntity();
            entity.setStatDate(statDate);
            entity.setDirectionId(directionId);
            entity.setPlatformId(platformId);
            entity.setSkillName(skillName);
            entity.setNormalizedName(normalizedName);
            entity.setCategory(category);
            entity.setJobCount(jobCount());
            entity.setMentionCount(mentionCount);
            entity.setAvgConfidence(avgConfidence());
            entity.setAvgSalaryMin(avgSalary(salaryMinByJob));
            entity.setAvgSalaryMax(avgSalary(salaryMaxByJob));
            entity.setRankNo(rankNo);
            entity.setCreatedAt(createdAt);
            return entity;
        }

        /**
         * Calculates average confidence across mentions.
         *
         * @return average confidence rounded to 4 decimals
         */
        private BigDecimal avgConfidence() {
            if (mentionCount == 0) {
                return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
            }
            return confidenceSum.divide(BigDecimal.valueOf(mentionCount), 4, RoundingMode.HALF_UP);
        }

        /**
         * Calculates average salary once per unique job.
         *
         * @param salaryByJob salary values keyed by job id
         * @return average salary rounded to 2 decimals, or null when no salary is available
         */
        private BigDecimal avgSalary(Map<Long, BigDecimal> salaryByJob) {
            if (salaryByJob.isEmpty()) {
                return null;
            }
            BigDecimal sum = salaryByJob.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            return sum.divide(BigDecimal.valueOf(salaryByJob.size()), 2, RoundingMode.HALF_UP);
        }
    }
}
