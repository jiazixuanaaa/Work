package com.example.boss.service.impl;

import com.example.boss.dto.GenerateLearningRecommendationRequest;
import com.example.boss.dto.LearningRecommendationQueryRequest;
import com.example.boss.dto.LearningRecommendationResponse;
import com.example.boss.domain.LearningResponseSanitizer;
import com.example.boss.domain.LearningRecommendationScore;
import com.example.boss.domain.LearningRecommendationScoreInput;
import com.example.boss.domain.LearningRecommendationScorer;
import com.example.boss.domain.SkillStatResponseSanitizer;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.LearningItemStatus;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.LearningRepository;
import com.example.boss.repository.PersonalSkillRepository;
import com.example.boss.repository.SkillRepository;
import com.example.boss.service.LearningRecommendationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default learning recommendation service based on deterministic scoring rules.
 */
@Service
public class LearningRecommendationServiceImpl implements LearningRecommendationService {

    private static final int TREND_WINDOW_DAYS = 7;

    private static final int MAX_PLAN_WEEKS = 12;

    private final SkillRepository skillRepository;

    private final PersonalSkillRepository personalSkillRepository;

    private final DirectionRepository directionRepository;

    private final LearningRepository learningRepository;

    /**
     * Creates the learning recommendation service.
     *
     * @param skillRepository market skill statistics repository
     * @param personalSkillRepository personal skill repository
     * @param directionRepository direction repository
     * @param learningRepository learning repository
     */
    public LearningRecommendationServiceImpl(SkillRepository skillRepository,
                                             PersonalSkillRepository personalSkillRepository,
                                             DirectionRepository directionRepository,
                                             LearningRepository learningRepository) {
        this.skillRepository = skillRepository;
        this.personalSkillRepository = personalSkillRepository;
        this.directionRepository = directionRepository;
        this.learningRepository = learningRepository;
    }

    @Override
    public List<LearningRecommendationResponse> list(LearningRecommendationQueryRequest request) {
        validateRecommendationRequest(request.getDirectionId(), request.getStartDate(), request.getEndDate());
        JobDirectionEntity direction = requireDirection(request.getDirectionId());
        return learningRepository.listRecommendations(request.getDirectionId(), request.getStartDate(), request.getEndDate())
                .stream()
                .filter(LearningResponseSanitizer::hasRequiredRecommendationFields)
                .map(entity -> toResponse(entity, direction.getName()))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<LearningRecommendationResponse> generate(GenerateLearningRecommendationRequest request) {
        validateRecommendationRequest(request.getDirectionId(), request.getStartDate(), request.getEndDate());
        JobDirectionEntity direction = requireDirection(request.getDirectionId());
        LocalDate recentStartDate = request.getEndDate().minusDays(TREND_WINDOW_DAYS - 1L);
        LocalDate previousStartDate = recentStartDate.minusDays(TREND_WINDOW_DAYS);
        List<DailySkillStatEntity> stats = validSkillStats(skillRepository.listStats(
                request.getDirectionId(),
                null,
                request.getStartDate(),
                request.getEndDate(),
                null));
        List<DailySkillStatEntity> trendStats = validSkillStats(skillRepository.listStats(
                request.getDirectionId(),
                null,
                previousStartDate,
                request.getEndDate(),
                null));

        learningRepository.deletePlanItems(request.getDirectionId());
        learningRepository.deleteRecommendations(request.getDirectionId(), request.getStartDate(), request.getEndDate());
        if (stats.isEmpty()) {
            return List.of();
        }

        List<RecommendationAggregate> aggregates = aggregateStats(stats);
        List<LearningRecommendationEntity> recommendations = scoreRecommendations(
                request,
                aggregates,
                trendStats,
                recentStartDate,
                direction);
        for (LearningRecommendationEntity recommendation : recommendations) {
            learningRepository.insertRecommendation(recommendation);
        }
        generatePlanItems(direction, recommendations);
        return recommendations.stream()
                .filter(LearningResponseSanitizer::hasRequiredRecommendationFields)
                .map(entity -> toResponse(entity, direction.getName()))
                .toList();
    }

    private List<LearningRecommendationEntity> scoreRecommendations(GenerateLearningRecommendationRequest request,
                                                                    List<RecommendationAggregate> aggregates,
                                                                    List<DailySkillStatEntity> trendStats,
                                                                    LocalDate recentStartDate,
                                                                    JobDirectionEntity direction) {
        int maxJobCount = aggregates.stream()
                .mapToInt(RecommendationAggregate::getJobCount)
                .max()
                .orElse(0);
        BigDecimal maxAvgSalaryMax = aggregates.stream()
                .map(RecommendationAggregate::avgSalaryMax)
                .filter(value -> value != null && value.compareTo(BigDecimal.ZERO) > 0)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        Map<String, Integer> recentJobCounts = sumJobCounts(trendStats, recentStartDate, request.getEndDate());
        Map<String, Integer> previousJobCounts = sumJobCounts(
                trendStats,
                recentStartDate.minusDays(TREND_WINDOW_DAYS),
                recentStartDate.minusDays(1));
        Map<String, PersonalSkillProfileEntity> personalSkillMap = personalSkillRepository.listPriorityEnabled()
                .stream()
                .filter(LearningResponseSanitizer::hasPersonalSkillScoringKey)
                .collect(Collectors.toMap(
                        skill -> LearningResponseSanitizer.textOrEmpty(skill.getNormalizedName()),
                        Function.identity(),
                        (left, right) -> left));

        List<RecommendationAggregate> marketRankedAggregates = aggregates.stream()
                .sorted(Comparator.comparing(RecommendationAggregate::getJobCount).reversed()
                        .thenComparing(Comparator.comparing(RecommendationAggregate::getMentionCount).reversed())
                        .thenComparing(RecommendationAggregate::getNormalizedName))
                .toList();
        Map<String, Integer> rankBySkill = new LinkedHashMap<>();
        for (int index = 0; index < marketRankedAggregates.size(); index++) {
            rankBySkill.put(marketRankedAggregates.get(index).getNormalizedName(), index + 1);
        }

        LocalDateTime now = LocalDateTime.now();
        List<LearningRecommendationEntity> recommendations = new ArrayList<>();
        for (RecommendationAggregate aggregate : aggregates) {
            Integer rankNo = rankBySkill.get(aggregate.getNormalizedName());
            PersonalSkillProfileEntity personalSkill = personalSkillMap.get(aggregate.getNormalizedName());
            LearningRecommendationScore score = LearningRecommendationScorer.score(
                    LearningRecommendationScoreInput.builder()
                            .jobCount(aggregate.getJobCount())
                            .maxJobCount(maxJobCount)
                            .recentJobCount(recentJobCounts.getOrDefault(aggregate.getNormalizedName(), 0))
                            .previousJobCount(previousJobCounts.getOrDefault(aggregate.getNormalizedName(), 0))
                            .currentLevel(personalSkill == null ? null : personalSkill.getCurrentLevel())
                            .marketRank(rankNo)
                            .avgSalaryMax(aggregate.avgSalaryMax())
                            .maxAvgSalaryMax(maxAvgSalaryMax)
                            .category(aggregate.getCategory())
                            .build());
            recommendations.add(buildRecommendation(
                    request,
                    direction,
                    aggregate,
                    personalSkill,
                    score,
                    now));
        }
        recommendations.sort(Comparator.comparing(LearningRecommendationEntity::getPriorityScore).reversed()
                .thenComparing(LearningRecommendationEntity::getNormalizedName));
        return recommendations;
    }

    private LearningRecommendationEntity buildRecommendation(GenerateLearningRecommendationRequest request,
                                                            JobDirectionEntity direction,
                                                            RecommendationAggregate aggregate,
                                                            PersonalSkillProfileEntity personalSkill,
                                                            LearningRecommendationScore score,
                                                            LocalDateTime now) {
        LearningRecommendationEntity entity = new LearningRecommendationEntity();
        entity.setDirectionId(request.getDirectionId());
        entity.setSkillId(personalSkill == null ? null : personalSkill.getSkillId());
        entity.setSkillName(aggregate.getSkillName());
        entity.setNormalizedName(aggregate.getNormalizedName());
        entity.setCategory(aggregate.getCategory());
        entity.setStatStartDate(request.getStartDate());
        entity.setStatEndDate(request.getEndDate());
        entity.setPriorityScore(score.getPriorityScore());
        entity.setMarketHeatScore(score.getMarketHeatScore());
        entity.setTrendGrowthScore(score.getTrendGrowthScore());
        entity.setPersonalGapScore(score.getPersonalGapScore());
        entity.setSalarySignalScore(score.getSalarySignalScore());
        entity.setFoundationWeightScore(score.getFoundationWeightScore());
        entity.setCurrentLevel(score.getCurrentLevel());
        entity.setTargetLevel(score.getTargetLevel());
        entity.setEvidenceSummary(String.format(
                "%s 在 %s 至 %s 的%s统计中覆盖 %d 个岗位、%d 次技能提及。",
                aggregate.getSkillName(),
                request.getStartDate(),
                request.getEndDate(),
                direction.getName(),
                aggregate.getJobCount(),
                aggregate.getMentionCount()));
        entity.setAiExplanation(String.format(
                "规则生成说明：%s 的市场热度 %.2f、趋势 %.2f、个人差距 %.2f，建议按评分优先级安排学习。",
                aggregate.getSkillName(),
                score.getMarketHeatScore(),
                score.getTrendGrowthScore(),
                score.getPersonalGapScore()));
        entity.setGeneratedAt(now);
        entity.setCreatedAt(now);
        return entity;
    }

    private void generatePlanItems(JobDirectionEntity direction, List<LearningRecommendationEntity> recommendations) {
        List<LearningRecommendationEntity> orderedRecommendations = orderPlanRecommendations(recommendations);
        LocalDate startDate = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        for (int index = 0; index < orderedRecommendations.size(); index++) {
            LearningRecommendationEntity recommendation = orderedRecommendations.get(index);
            int weekNo = index + 1;
            LocalDate plannedStartDate = startDate.plusWeeks(index);
            LearningPlanItemEntity entity = new LearningPlanItemEntity();
            entity.setRecommendationId(recommendation.getId());
            entity.setDirectionId(direction.getId());
            entity.setWeekNo(weekNo);
            entity.setSkillName(recommendation.getSkillName());
            entity.setNormalizedName(recommendation.getNormalizedName());
            entity.setCurrentLevel(recommendation.getCurrentLevel());
            entity.setTargetLevel(recommendation.getTargetLevel());
            entity.setLearningGoal(String.format(
                    "第 %d 周将 %s 从 L%d 推进到 L%d，掌握其在%s岗位中的核心使用场景。",
                    weekNo,
                    recommendation.getSkillName(),
                    recommendation.getCurrentLevel(),
                    recommendation.getTargetLevel(),
                    direction.getName()));
            entity.setPracticeTask(String.format(
                    "围绕 %s 完成一个可运行练习，并记录关键配置、核心代码和踩坑点。",
                    recommendation.getSkillName()));
            entity.setAcceptanceCriteria(String.format(
                    "能够独立说明 %s 的核心概念，并提交一个通过本地验证的练习结果。",
                    recommendation.getSkillName()));
            entity.setStatus(LearningItemStatus.NOT_STARTED.name());
            entity.setPlannedStartDate(plannedStartDate);
            entity.setPlannedEndDate(plannedStartDate.plusDays(6));
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            learningRepository.insertPlanItem(entity);
        }
    }

    private List<LearningRecommendationEntity> orderPlanRecommendations(List<LearningRecommendationEntity> recommendations) {
        List<LearningRecommendationEntity> candidates = recommendations.stream()
                .limit(MAX_PLAN_WEEKS)
                .collect(Collectors.toCollection(ArrayList::new));
        List<LearningRecommendationEntity> ordered = new ArrayList<>();
        while (!candidates.isEmpty()) {
            boolean preferFoundation = ordered.size() < 4;
            int selectedIndex = findCandidateIndex(candidates, ordered, preferFoundation);
            if (selectedIndex < 0) {
                selectedIndex = findCandidateIndex(candidates, ordered, false);
            }
            if (selectedIndex < 0) {
                selectedIndex = 0;
            }
            ordered.add(candidates.remove(selectedIndex));
        }
        return ordered;
    }

    private int findCandidateIndex(List<LearningRecommendationEntity> candidates,
                                   List<LearningRecommendationEntity> ordered,
                                   boolean preferFoundation) {
        for (int index = 0; index < candidates.size(); index++) {
            LearningRecommendationEntity candidate = candidates.get(index);
            if (preferFoundation && !LearningRecommendationScorer.isFoundationCategory(candidate.getCategory())) {
                continue;
            }
            if (!wouldExceedConsecutiveCategory(ordered, candidate.getCategory())) {
                return index;
            }
        }
        return -1;
    }

    private boolean wouldExceedConsecutiveCategory(List<LearningRecommendationEntity> ordered, String category) {
        if (ordered.size() < 3) {
            return false;
        }
        int size = ordered.size();
        return ordered.get(size - 1).getCategory().equals(category)
                && ordered.get(size - 2).getCategory().equals(category)
                && ordered.get(size - 3).getCategory().equals(category);
    }

    private List<RecommendationAggregate> aggregateStats(List<DailySkillStatEntity> stats) {
        Map<String, RecommendationAggregate> aggregateMap = new LinkedHashMap<>();
        for (DailySkillStatEntity stat : stats) {
            RecommendationAggregate aggregate = aggregateMap.computeIfAbsent(
                    SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                    ignored -> new RecommendationAggregate(stat));
            aggregate.add(stat);
        }
        return new ArrayList<>(aggregateMap.values());
    }

    private Map<String, Integer> sumJobCounts(List<DailySkillStatEntity> stats, LocalDate startDate, LocalDate endDate) {
        return stats.stream()
                .filter(stat -> !stat.getStatDate().isBefore(startDate) && !stat.getStatDate().isAfter(endDate))
                .collect(Collectors.groupingBy(
                        stat -> SkillStatResponseSanitizer.requiredText(stat.getNormalizedName()),
                        Collectors.summingInt(stat -> SkillStatResponseSanitizer.nonNegativeCount(stat.getJobCount()))));
    }

    private void validateRecommendationRequest(Long directionId, LocalDate startDate, LocalDate endDate) {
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

    private JobDirectionEntity requireDirection(Long directionId) {
        JobDirectionEntity direction = directionRepository.getById(directionId);
        if (direction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位方向不存在");
        }
        return direction;
    }

    private LearningRecommendationResponse toResponse(LearningRecommendationEntity entity, String directionName) {
        return LearningRecommendationResponse.builder()
                .id(entity.getId())
                .directionId(entity.getDirectionId())
                .directionName(LearningResponseSanitizer.textOrEmpty(directionName))
                .skillName(LearningResponseSanitizer.textOrEmpty(entity.getSkillName()))
                .normalizedName(LearningResponseSanitizer.textOrEmpty(entity.getNormalizedName()))
                .category(LearningResponseSanitizer.parseSkillCategory(entity.getCategory()))
                .statStartDate(entity.getStatStartDate())
                .statEndDate(entity.getStatEndDate())
                .priorityScore(LearningResponseSanitizer.boundedScore(entity.getPriorityScore()))
                .marketHeatScore(LearningResponseSanitizer.boundedScore(entity.getMarketHeatScore()))
                .trendGrowthScore(LearningResponseSanitizer.boundedScore(entity.getTrendGrowthScore()))
                .personalGapScore(LearningResponseSanitizer.boundedScore(entity.getPersonalGapScore()))
                .salarySignalScore(LearningResponseSanitizer.boundedScore(entity.getSalarySignalScore()))
                .foundationWeightScore(LearningResponseSanitizer.boundedScore(entity.getFoundationWeightScore()))
                .currentLevel(LearningResponseSanitizer.boundedLevel(entity.getCurrentLevel()))
                .targetLevel(LearningResponseSanitizer.boundedLevel(entity.getTargetLevel()))
                .evidenceSummary(LearningResponseSanitizer.textOrEmpty(entity.getEvidenceSummary()))
                .aiExplanation(LearningResponseSanitizer.textOrEmpty(entity.getAiExplanation()))
                .generatedAt(entity.getGeneratedAt())
                .build();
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
     * Mutable aggregate for one normalized skill in a recommendation window.
     */
    private static final class RecommendationAggregate {

        private final String skillName;

        private final String normalizedName;

        private final String category;

        private int jobCount;

        private int mentionCount;

        private BigDecimal salaryMaxSum = BigDecimal.ZERO;

        private int salaryMaxCount;

        private RecommendationAggregate(DailySkillStatEntity firstStat) {
            this.skillName = SkillStatResponseSanitizer.requiredText(firstStat.getSkillName());
            this.normalizedName = SkillStatResponseSanitizer.requiredText(firstStat.getNormalizedName());
            this.category = SkillStatResponseSanitizer.requiredText(firstStat.getCategory());
        }

        private void add(DailySkillStatEntity stat) {
            jobCount += SkillStatResponseSanitizer.nonNegativeCount(stat.getJobCount());
            mentionCount += SkillStatResponseSanitizer.nonNegativeCount(stat.getMentionCount());
            if (stat.getAvgSalaryMax() != null && stat.getAvgSalaryMax().compareTo(BigDecimal.ZERO) > 0) {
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

        private BigDecimal avgSalaryMax() {
            if (salaryMaxCount == 0) {
                return null;
            }
            return salaryMaxSum.divide(BigDecimal.valueOf(salaryMaxCount), 2, RoundingMode.HALF_UP);
        }
    }
}
