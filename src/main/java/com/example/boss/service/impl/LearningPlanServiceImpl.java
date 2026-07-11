package com.example.boss.service.impl;

import com.example.boss.dto.LearningPlanItemResponse;
import com.example.boss.dto.LearningPlanQueryRequest;
import com.example.boss.domain.LearningResponseSanitizer;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.LearningRepository;
import com.example.boss.service.LearningPlanService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default learning plan query service.
 */
@Service
public class LearningPlanServiceImpl implements LearningPlanService {

    private final LearningRepository learningRepository;

    private final DirectionRepository directionRepository;

    /**
     * Creates the learning plan service.
     *
     * @param learningRepository learning repository
     * @param directionRepository direction repository
     */
    public LearningPlanServiceImpl(LearningRepository learningRepository, DirectionRepository directionRepository) {
        this.learningRepository = learningRepository;
        this.directionRepository = directionRepository;
    }

    @Override
    public List<LearningPlanItemResponse> list(LearningPlanQueryRequest request) {
        if (request.getDirectionId() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "directionId 必填");
        }
        JobDirectionEntity direction = requireDirection(request.getDirectionId());
        return learningRepository.listPlanItems(request.getDirectionId())
                .stream()
                .filter(LearningResponseSanitizer::hasRequiredPlanItemFields)
                .map(entity -> toResponse(entity, direction.getName()))
                .toList();
    }

    private JobDirectionEntity requireDirection(Long directionId) {
        JobDirectionEntity direction = directionRepository.getById(directionId);
        if (direction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位方向不存在");
        }
        return direction;
    }

    private LearningPlanItemResponse toResponse(LearningPlanItemEntity entity, String directionName) {
        return LearningPlanItemResponse.builder()
                .id(entity.getId())
                .recommendationId(entity.getRecommendationId())
                .directionId(entity.getDirectionId())
                .directionName(LearningResponseSanitizer.textOrEmpty(directionName))
                .weekNo(entity.getWeekNo())
                .skillName(LearningResponseSanitizer.textOrEmpty(entity.getSkillName()))
                .normalizedName(LearningResponseSanitizer.textOrEmpty(entity.getNormalizedName()))
                .currentLevel(LearningResponseSanitizer.boundedLevel(entity.getCurrentLevel()))
                .targetLevel(LearningResponseSanitizer.boundedLevel(entity.getTargetLevel()))
                .learningGoal(LearningResponseSanitizer.textOrEmpty(entity.getLearningGoal()))
                .practiceTask(LearningResponseSanitizer.textOrEmpty(entity.getPracticeTask()))
                .acceptanceCriteria(LearningResponseSanitizer.textOrEmpty(entity.getAcceptanceCriteria()))
                .status(LearningResponseSanitizer.parseLearningItemStatus(entity.getStatus()))
                .plannedStartDate(entity.getPlannedStartDate())
                .plannedEndDate(entity.getPlannedEndDate())
                .build();
    }
}
