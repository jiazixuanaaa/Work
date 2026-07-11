package com.example.boss.service.impl;

import com.example.boss.dto.SkillRankingItemResponse;
import com.example.boss.dto.SkillRankingQueryRequest;
import com.example.boss.dto.SkillTrendPointResponse;
import com.example.boss.dto.SkillTrendQueryRequest;
import com.example.boss.dto.SkillTrendSeriesResponse;
import com.example.boss.domain.SkillStatResponseSanitizer;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.SkillRepository;
import com.example.boss.service.SkillQueryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Default skill query service using daily aggregated statistics.
 */
@Service
public class SkillQueryServiceImpl implements SkillQueryService {

    private static final int MAX_TREND_SKILL_COUNT = 5;

    private static final int TREND_WINDOW_DAYS = 7;

    private final SkillRepository skillRepository;

    /**
     * Creates the skill query service.
     *
     * @param skillRepository skill repository
     */
    public SkillQueryServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public List<SkillRankingItemResponse> ranking(SkillRankingQueryRequest request) {
        validateRankingRequest(request);
        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listStats(
                request.getDirectionId(),
                request.getPlatformId(),
                request.getStartDate(),
                request.getEndDate(),
                request.getCategory()));
        if (stats.isEmpty()) {
            return List.of();
        }

        LocalDate recentStartDate = request.getEndDate().minusDays(TREND_WINDOW_DAYS - 1L);
        LocalDate previousStartDate = recentStartDate.minusDays(TREND_WINDOW_DAYS);
        List<DailySkillStatEntity> trendWindowStats = validSkillStats(skillRepository.listStats(
                request.getDirectionId(),
                request.getPlatformId(),
                previousStartDate,
                request.getEndDate(),
                request.getCategory()));
        Map<String, Integer> recentCounts = sumJobCounts(trendWindowStats, recentStartDate, request.getEndDate());
        Map<String, Integer> previousCounts = sumJobCounts(
                trendWindowStats,
                previousStartDate,
                recentStartDate.minusDays(1));

        List<SkillAggregate> aggregates = aggregateRanking(stats);
        aggregates.sort(Comparator.comparing(SkillAggregate::getMentionCount).reversed()
                .thenComparing(Comparator.comparing(SkillAggregate::getJobCount).reversed())
                .thenComparing(SkillAggregate::getNormalizedName));
        List<SkillRankingItemResponse> responses = new ArrayList<>();
        for (int index = 0; index < aggregates.size(); index++) {
            SkillAggregate aggregate = aggregates.get(index);
            responses.add(toRankingResponse(
                    index + 1,
                    aggregate,
                    trendChangeRate(
                            recentCounts.getOrDefault(aggregate.getNormalizedName(), 0),
                            previousCounts.getOrDefault(aggregate.getNormalizedName(), 0))));
        }
        return responses;
    }

    @Override
    public List<SkillTrendSeriesResponse> trends(SkillTrendQueryRequest request) {
        validateTrendRequest(request);
        List<String> normalizedNames = request.getSkillNames().stream()
                .map(this::normalizeSkillName)
                .distinct()
                .toList();
        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listStatsByNormalizedNames(
                request.getDirectionId(),
                request.getPlatformId(),
                request.getStartDate(),
                request.getEndDate(),
                normalizedNames));
        if (stats.isEmpty()) {
            return List.of();
        }

        Map<String, List<DailySkillStatEntity>> statsBySkill = stats.stream()
                .collect(Collectors.groupingBy(
                        stat -> SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                        LinkedHashMap::new,
                        Collectors.toList()));
        Map<String, String> displayNameByNormalizedName = request.getSkillNames().stream()
                .collect(Collectors.toMap(this::normalizeSkillName, String::trim, (left, right) -> left));
        return normalizedNames.stream()
                .filter(statsBySkill::containsKey)
                .map(normalizedName -> toTrendSeries(
                        displayNameByNormalizedName.get(normalizedName),
                        normalizedName,
                        statsBySkill.get(normalizedName),
                        request.getStartDate(),
                        request.getEndDate()))
                .toList();
    }

    private List<SkillAggregate> aggregateRanking(List<DailySkillStatEntity> stats) {
        Map<String, SkillAggregate> aggregates = new LinkedHashMap<>();
        for (DailySkillStatEntity stat : stats) {
            SkillAggregate aggregate = aggregates.computeIfAbsent(
                    SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                    ignored -> new SkillAggregate(stat));
            aggregate.add(stat);
        }
        return new ArrayList<>(aggregates.values());
    }

    private Map<String, Integer> sumJobCounts(List<DailySkillStatEntity> stats, LocalDate startDate, LocalDate endDate) {
        return stats.stream()
                .filter(stat -> !stat.getStatDate().isBefore(startDate) && !stat.getStatDate().isAfter(endDate))
                .collect(Collectors.groupingBy(
                        stat -> SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                        Collectors.summingInt(stat -> SkillStatResponseSanitizer.nonNegativeCount(stat.getJobCount()))));
    }

    private SkillRankingItemResponse toRankingResponse(Integer rankNo,
                                                       SkillAggregate aggregate,
                                                       BigDecimal trendChangeRate) {
        return SkillRankingItemResponse.builder()
                .rankNo(rankNo)
                .skillName(aggregate.getSkillName())
                .normalizedName(aggregate.getNormalizedName())
                .category(SkillStatResponseSanitizer.parseCategory(aggregate.getCategory()))
                .jobCount(aggregate.getJobCount())
                .mentionCount(aggregate.getMentionCount())
                .avgConfidence(aggregate.avgConfidence())
                .avgSalaryMin(aggregate.avgSalaryMin())
                .avgSalaryMax(aggregate.avgSalaryMax())
                .trendChangeRate(trendChangeRate)
                .build();
    }

    private SkillTrendSeriesResponse toTrendSeries(String requestedSkillName,
                                                   String normalizedName,
                                                   List<DailySkillStatEntity> stats,
                                                   LocalDate startDate,
                                                   LocalDate endDate) {
        DailySkillStatEntity firstStat = stats.get(0);
        Map<LocalDate, DailySkillStatEntity> statByDate = stats.stream()
                .collect(Collectors.toMap(DailySkillStatEntity::getStatDate, Function.identity(), this::mergeDailyStat));
        List<SkillTrendPointResponse> points = startDate.datesUntil(endDate.plusDays(1))
                .map(date -> toTrendPoint(date, statByDate.get(date)))
                .toList();
        return SkillTrendSeriesResponse.builder()
                .skillName(StringUtils.hasText(requestedSkillName)
                        ? requestedSkillName
                        : SkillStatResponseSanitizer.requiredText(firstStat.getSkillName()))
                .normalizedName(normalizedName)
                .category(SkillStatResponseSanitizer.parseCategory(firstStat.getCategory()))
                .points(points)
                .build();
    }

    private DailySkillStatEntity mergeDailyStat(DailySkillStatEntity left, DailySkillStatEntity right) {
        DailySkillStatEntity merged = new DailySkillStatEntity();
        merged.setStatDate(left.getStatDate());
        merged.setJobCount(SkillStatResponseSanitizer.nonNegativeCount(left.getJobCount())
                + SkillStatResponseSanitizer.nonNegativeCount(right.getJobCount()));
        merged.setMentionCount(SkillStatResponseSanitizer.nonNegativeCount(left.getMentionCount())
                + SkillStatResponseSanitizer.nonNegativeCount(right.getMentionCount()));
        return merged;
    }

    private SkillTrendPointResponse toTrendPoint(LocalDate date, DailySkillStatEntity stat) {
        return SkillTrendPointResponse.builder()
                .statDate(date)
                .jobCount(stat == null ? 0 : SkillStatResponseSanitizer.nonNegativeCount(stat.getJobCount()))
                .mentionCount(stat == null ? 0 : SkillStatResponseSanitizer.nonNegativeCount(stat.getMentionCount()))
                .build();
    }

    private BigDecimal trendChangeRate(int recentJobCount, int previousJobCount) {
        int denominator = Math.max(previousJobCount, 1);
        return BigDecimal.valueOf(recentJobCount - previousJobCount)
                .divide(BigDecimal.valueOf(denominator), 4, RoundingMode.HALF_UP);
    }

    private void validateRankingRequest(SkillRankingQueryRequest request) {
        validateCommonRequired(request.getDirectionId(), request.getStartDate(), request.getEndDate());
    }

    private void validateTrendRequest(SkillTrendQueryRequest request) {
        validateCommonRequired(request.getDirectionId(), request.getStartDate(), request.getEndDate());
        if (request.getSkillNames() == null || request.getSkillNames().isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "skillNames 必填");
        }
        List<String> names = request.getSkillNames().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList();
        if (names.isEmpty() || names.size() > MAX_TREND_SKILL_COUNT) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "skillNames 数量必须在 1 到 5 之间");
        }
        request.setSkillNames(names);
    }

    private void validateCommonRequired(Long directionId, LocalDate startDate, LocalDate endDate) {
        if (directionId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "directionId 必填");
        }
        if (startDate == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 必填");
        }
        if (endDate == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "endDate 必填");
        }
        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 不能晚于 endDate");
        }
    }

    private String normalizeSkillName(String skillName) {
        return skillName.trim().toLowerCase().replaceAll("[\\s-]+", "_");
    }

    private List<DailySkillStatEntity> validSkillStats(List<DailySkillStatEntity> stats) {
        if (stats == null || stats.isEmpty()) {
            return List.of();
        }
        return stats.stream()
                .filter(SkillStatResponseSanitizer::hasRequiredSkillFields)
                .toList();
    }

    /**
     * Mutable aggregate for one normalized skill in a ranking window.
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
