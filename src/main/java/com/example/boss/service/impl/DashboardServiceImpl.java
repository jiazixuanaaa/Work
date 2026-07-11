package com.example.boss.service.impl;

import com.example.boss.dto.DashboardOverviewResponse;
import com.example.boss.dto.DashboardQueryRequest;
import com.example.boss.dto.DirectionComparisonItemResponse;
import com.example.boss.dto.PlatformComparisonItemResponse;
import com.example.boss.dto.SkillRankingItemResponse;
import com.example.boss.domain.SkillStatResponseSanitizer;
import com.example.boss.domain.TaskStatusSanitizer;
import com.example.boss.entity.CollectionTaskEntity;
import com.example.boss.entity.CollectionTaskRunEntity;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.TaskStatus;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DashboardRepository;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.repository.SkillRepository;
import com.example.boss.service.DashboardService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Default dashboard service built from real collection, statistic, and recommendation tables.
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final int TOP_SKILL_LIMIT = 10;

    private static final int TOP_DIRECTION_SKILL_LIMIT = 5;

    private final DashboardRepository dashboardRepository;

    private final SkillRepository skillRepository;

    private final PlatformRepository platformRepository;

    private final DirectionRepository directionRepository;

    /**
     * Creates the dashboard service.
     *
     * @param dashboardRepository dashboard repository
     * @param skillRepository skill repository
     * @param platformRepository platform repository
     * @param directionRepository direction repository
     */
    public DashboardServiceImpl(DashboardRepository dashboardRepository,
                                SkillRepository skillRepository,
                                PlatformRepository platformRepository,
                                DirectionRepository directionRepository) {
        this.dashboardRepository = dashboardRepository;
        this.skillRepository = skillRepository;
        this.platformRepository = platformRepository;
        this.directionRepository = directionRepository;
    }

    @Override
    public DashboardOverviewResponse overview(DashboardQueryRequest request) {
        validateDateRange(request);
        LocalDate today = LocalDate.now();
        List<JobPostingSnapshotEntity> todaySnapshots = validSnapshots(dashboardRepository.listSnapshots(
                request.getDirectionId(),
                today,
                today));
        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listAllPlatformStats(
                request.getDirectionId(),
                request.getStartDate(),
                request.getEndDate()));
        CollectionTaskEntity latestTask = dashboardRepository.latestTask();
        Long highPriorityCount = dashboardRepository.countHighPriorityRecommendations(
                request.getDirectionId(),
                request.getStartDate(),
                request.getEndDate());
        return DashboardOverviewResponse.builder()
                .todayJobCount((int) todaySnapshots.stream().map(JobPostingSnapshotEntity::getJobId).distinct().count())
                .todaySnapshotCount(todaySnapshots.size())
                .skillCount((int) stats.stream().map(DailySkillStatEntity::getNormalizedName).distinct().count())
                .highPriorityRecommendationCount(highPriorityCount.intValue())
                .latestTaskStatus(latestTask == null
                        ? TaskStatus.PENDING
                        : TaskStatusSanitizer.failedWhenInvalid(latestTask.getStatus()))
                .topSkills(topSkills(stats))
                .build();
    }

    @Override
    public List<PlatformComparisonItemResponse> platformComparison(DashboardQueryRequest request) {
        validateDateRange(request);
        List<JobPostingSnapshotEntity> snapshots = validSnapshots(dashboardRepository.listSnapshots(
                request.getDirectionId(),
                request.getStartDate(),
                request.getEndDate()));
        Map<Long, CollectionTaskRunEntity> runMap = taskRunMap(snapshots);
        Map<Long, Set<Long>> jobIdsByPlatform = new HashMap<>();
        for (JobPostingSnapshotEntity snapshot : snapshots) {
            CollectionTaskRunEntity run = runMap.get(snapshot.getTaskRunId());
            if (run != null && run.getPlatformId() != null) {
                jobIdsByPlatform.computeIfAbsent(run.getPlatformId(), ignored -> new HashSet<>()).add(snapshot.getJobId());
            }
        }

        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listPlatformStats(
                request.getDirectionId(),
                request.getStartDate(),
                request.getEndDate())).stream()
                .filter(stat -> stat.getPlatformId() != null)
                .toList();
        Map<Long, List<DailySkillStatEntity>> statsByPlatform = stats.stream()
                .collect(Collectors.groupingBy(DailySkillStatEntity::getPlatformId));
        Set<Long> platformIds = new HashSet<>();
        platformIds.addAll(jobIdsByPlatform.keySet());
        platformIds.addAll(statsByPlatform.keySet());
        Map<Long, JobPlatformEntity> platformMap = platformRepository.mapById();
        return platformIds.stream()
                .sorted()
                .map(platformId -> toPlatformComparisonItem(
                        platformId,
                        platformMap.get(platformId),
                        jobIdsByPlatform.getOrDefault(platformId, Set.of()).size(),
                        statsByPlatform.getOrDefault(platformId, List.of())))
                .toList();
    }

    @Override
    public List<DirectionComparisonItemResponse> directionComparison(DashboardQueryRequest request) {
        validateDateRange(request);
        List<JobPostingSnapshotEntity> snapshots = validSnapshots(dashboardRepository.listSnapshots(
                null,
                request.getStartDate(),
                request.getEndDate()));
        Map<Long, Set<Long>> jobIdsByDirection = snapshots.stream()
                .filter(snapshot -> snapshot.getDirectionId() != null)
                .collect(Collectors.groupingBy(
                        JobPostingSnapshotEntity::getDirectionId,
                        Collectors.mapping(JobPostingSnapshotEntity::getJobId, Collectors.toSet())));
        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listAllPlatformStats(
                null,
                request.getStartDate(),
                request.getEndDate())).stream()
                .filter(stat -> stat.getDirectionId() != null)
                .toList();
        Map<Long, List<DailySkillStatEntity>> statsByDirection = stats.stream()
                .collect(Collectors.groupingBy(DailySkillStatEntity::getDirectionId));
        Set<Long> directionIds = new HashSet<>();
        directionIds.addAll(jobIdsByDirection.keySet());
        directionIds.addAll(statsByDirection.keySet());
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();
        return directionIds.stream()
                .sorted()
                .map(directionId -> toDirectionComparisonItem(
                        directionId,
                        directionMap.get(directionId),
                        jobIdsByDirection.getOrDefault(directionId, Set.of()).size(),
                        statsByDirection.getOrDefault(directionId, List.of())))
                .toList();
    }

    private List<SkillRankingItemResponse> topSkills(List<DailySkillStatEntity> stats) {
        List<SkillAggregate> aggregates = aggregateSkills(stats);
        aggregates.sort(Comparator.comparing(SkillAggregate::getMentionCount).reversed()
                .thenComparing(Comparator.comparing(SkillAggregate::getJobCount).reversed())
                .thenComparing(SkillAggregate::getNormalizedName));
        List<SkillRankingItemResponse> responses = new ArrayList<>();
        int limit = Math.min(TOP_SKILL_LIMIT, aggregates.size());
        for (int index = 0; index < limit; index++) {
            SkillAggregate aggregate = aggregates.get(index);
            responses.add(SkillRankingItemResponse.builder()
                    .rankNo(index + 1)
                    .skillName(aggregate.getSkillName())
                    .normalizedName(aggregate.getNormalizedName())
                    .category(SkillStatResponseSanitizer.parseCategory(aggregate.getCategory()))
                    .jobCount(aggregate.getJobCount())
                    .mentionCount(aggregate.getMentionCount())
                    .avgConfidence(aggregate.avgConfidence())
                    .avgSalaryMin(aggregate.avgSalaryMin())
                    .avgSalaryMax(aggregate.avgSalaryMax())
                    .trendChangeRate(BigDecimal.ZERO)
                    .build());
        }
        return responses;
    }

    private PlatformComparisonItemResponse toPlatformComparisonItem(Long platformId,
                                                                    JobPlatformEntity platform,
                                                                    Integer jobCount,
                                                                    List<DailySkillStatEntity> stats) {
        return PlatformComparisonItemResponse.builder()
                .platformId(platformId)
                .platformName(platform == null ? "" : valueOrEmpty(platform.getName()))
                .jobCount(jobCount)
                .skillCount((int) stats.stream().map(DailySkillStatEntity::getNormalizedName).distinct().count())
                .avgSalaryMax(avgSalaryMax(stats))
                .build();
    }

    private DirectionComparisonItemResponse toDirectionComparisonItem(Long directionId,
                                                                      JobDirectionEntity direction,
                                                                      Integer jobCount,
                                                                      List<DailySkillStatEntity> stats) {
        return DirectionComparisonItemResponse.builder()
                .directionId(directionId)
                .directionName(direction == null ? "" : valueOrEmpty(direction.getName()))
                .jobCount(jobCount)
                .skillCount((int) stats.stream().map(DailySkillStatEntity::getNormalizedName).distinct().count())
                .avgSalaryMax(avgSalaryMax(stats))
                .topSkillNames(topDirectionSkillNames(stats))
                .build();
    }

    private List<String> topDirectionSkillNames(List<DailySkillStatEntity> stats) {
        return aggregateSkills(stats).stream()
                .sorted(Comparator.comparing(SkillAggregate::getMentionCount).reversed()
                        .thenComparing(Comparator.comparing(SkillAggregate::getJobCount).reversed())
                        .thenComparing(SkillAggregate::getNormalizedName))
                .limit(TOP_DIRECTION_SKILL_LIMIT)
                .map(SkillAggregate::getSkillName)
                .toList();
    }

    private List<SkillAggregate> aggregateSkills(List<DailySkillStatEntity> stats) {
        Map<String, SkillAggregate> aggregateMap = new LinkedHashMap<>();
        for (DailySkillStatEntity stat : stats) {
            aggregateMap.computeIfAbsent(
                    SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                    ignored -> new SkillAggregate(stat)).add(stat);
        }
        return new ArrayList<>(aggregateMap.values());
    }

    private BigDecimal avgSalaryMax(List<DailySkillStatEntity> stats) {
        List<BigDecimal> values = stats.stream()
                .map(DailySkillStatEntity::getAvgSalaryMax)
                .filter(value -> value != null)
                .toList();
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private Map<Long, CollectionTaskRunEntity> taskRunMap(List<JobPostingSnapshotEntity> snapshots) {
        Set<Long> runIds = snapshots.stream()
                .map(JobPostingSnapshotEntity::getTaskRunId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (runIds.isEmpty()) {
            return Map.of();
        }
        return dashboardRepository.listTaskRunsByIds(runIds)
                .stream()
                .filter(run -> run != null && run.getId() != null)
                .collect(Collectors.toMap(
                        CollectionTaskRunEntity::getId,
                        Function.identity(),
                        (left, right) -> left));
    }

    private void validateDateRange(DashboardQueryRequest request) {
        if (request.getStartDate() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 必填");
        }
        if (request.getEndDate() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "endDate 必填");
        }
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 不能晚于 endDate");
        }
    }

    private List<DailySkillStatEntity> validSkillStats(List<DailySkillStatEntity> stats) {
        if (stats == null || stats.isEmpty()) {
            return List.of();
        }
        return stats.stream()
                .filter(SkillStatResponseSanitizer::hasRequiredSkillFields)
                .toList();
    }

    private List<JobPostingSnapshotEntity> validSnapshots(List<JobPostingSnapshotEntity> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return List.of();
        }
        return snapshots.stream()
                .filter(snapshot -> snapshot != null && snapshot.getJobId() != null)
                .toList();
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * Mutable aggregate for dashboard skill rollups.
     */
    private static final class SkillAggregate {

        private final String skillName;

        private final String normalizedName;

        private final String category;

        private int jobCount;

        private int mentionCount;

        private BigDecimal weightedConfidenceSum = BigDecimal.ZERO;

        private BigDecimal salaryMinSum = BigDecimal.ZERO;

        private int salaryMinCount;

        private BigDecimal salaryMaxSum = BigDecimal.ZERO;

        private int salaryMaxCount;

        private SkillAggregate(DailySkillStatEntity firstStat) {
            this.skillName = SkillStatResponseSanitizer.requiredText(firstStat.getSkillName());
            this.normalizedName = SkillStatResponseSanitizer.requiredText(firstStat.getNormalizedName());
            this.category = SkillStatResponseSanitizer.requiredText(firstStat.getCategory());
        }

        private void add(DailySkillStatEntity stat) {
            int currentMentionCount = SkillStatResponseSanitizer.nonNegativeCount(stat.getMentionCount());
            jobCount += SkillStatResponseSanitizer.nonNegativeCount(stat.getJobCount());
            mentionCount += currentMentionCount;
            if (currentMentionCount > 0) {
                weightedConfidenceSum = weightedConfidenceSum.add(
                        SkillStatResponseSanitizer.boundedConfidence(stat.getAvgConfidence())
                                .multiply(BigDecimal.valueOf(currentMentionCount)));
            }
            if (stat.getAvgSalaryMin() != null) {
                salaryMinSum = salaryMinSum.add(stat.getAvgSalaryMin());
                salaryMinCount++;
            }
            if (stat.getAvgSalaryMax() != null) {
                salaryMaxSum = salaryMaxSum.add(stat.getAvgSalaryMax());
                salaryMaxCount++;
            }
        }

        private String getSkillName() {
            return skillName;
        }

        private String getNormalizedName() {
            return normalizedName;
        }

        private String getCategory() {
            return category;
        }

        private int getJobCount() {
            return jobCount;
        }

        private int getMentionCount() {
            return mentionCount;
        }

        private BigDecimal avgConfidence() {
            return weightedConfidenceSum.divide(BigDecimal.valueOf(Math.max(mentionCount, 1)), 4, RoundingMode.HALF_UP);
        }

        private BigDecimal avgSalaryMin() {
            return salaryMinCount == 0 ? null : salaryMinSum.divide(BigDecimal.valueOf(salaryMinCount), 2, RoundingMode.HALF_UP);
        }

        private BigDecimal avgSalaryMax() {
            return salaryMaxCount == 0 ? null : salaryMaxSum.divide(BigDecimal.valueOf(salaryMaxCount), 2, RoundingMode.HALF_UP);
        }

    }
}
