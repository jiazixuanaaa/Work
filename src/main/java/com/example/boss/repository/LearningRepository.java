package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.mapper.LearningPlanItemMapper;
import com.example.boss.mapper.LearningRecommendationMapper;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for generated learning recommendations and plans.
 */
@Repository
public class LearningRepository {

    private final LearningRecommendationMapper learningRecommendationMapper;

    private final LearningPlanItemMapper learningPlanItemMapper;

    /**
     * Creates the learning repository.
     *
     * @param learningRecommendationMapper recommendation mapper
     * @param learningPlanItemMapper plan item mapper
     */
    public LearningRepository(LearningRecommendationMapper learningRecommendationMapper,
                              LearningPlanItemMapper learningPlanItemMapper) {
        this.learningRecommendationMapper = learningRecommendationMapper;
        this.learningPlanItemMapper = learningPlanItemMapper;
    }

    /**
     * Lists recommendations for one direction and statistic window.
     *
     * @param directionId direction id
     * @param startDate statistic start date
     * @param endDate statistic end date
     * @return ordered recommendations
     */
    public List<LearningRecommendationEntity> listRecommendations(Long directionId,
                                                                  LocalDate startDate,
                                                                  LocalDate endDate) {
        return learningRecommendationMapper.selectList(new LambdaQueryWrapper<LearningRecommendationEntity>()
                .eq(LearningRecommendationEntity::getDirectionId, directionId)
                .eq(LearningRecommendationEntity::getStatStartDate, startDate)
                .eq(LearningRecommendationEntity::getStatEndDate, endDate)
                .orderByDesc(LearningRecommendationEntity::getPriorityScore)
                .orderByAsc(LearningRecommendationEntity::getId));
    }

    /**
     * Deletes recommendations for one direction and statistic window.
     *
     * @param directionId direction id
     * @param startDate statistic start date
     * @param endDate statistic end date
     */
    public void deleteRecommendations(Long directionId, LocalDate startDate, LocalDate endDate) {
        learningRecommendationMapper.delete(new LambdaQueryWrapper<LearningRecommendationEntity>()
                .eq(LearningRecommendationEntity::getDirectionId, directionId)
                .eq(LearningRecommendationEntity::getStatStartDate, startDate)
                .eq(LearningRecommendationEntity::getStatEndDate, endDate));
    }

    /**
     * Inserts one generated recommendation.
     *
     * @param entity generated recommendation
     */
    public void insertRecommendation(LearningRecommendationEntity entity) {
        learningRecommendationMapper.insert(entity);
    }

    /**
     * Lists learning plan items for one direction.
     *
     * @param directionId direction id
     * @return ordered plan items
     */
    public List<LearningPlanItemEntity> listPlanItems(Long directionId) {
        return learningPlanItemMapper.selectList(new LambdaQueryWrapper<LearningPlanItemEntity>()
                .eq(LearningPlanItemEntity::getDirectionId, directionId)
                .orderByAsc(LearningPlanItemEntity::getWeekNo)
                .orderByAsc(LearningPlanItemEntity::getId));
    }

    /**
     * Deletes all learning plan items for one direction.
     *
     * @param directionId direction id
     */
    public void deletePlanItems(Long directionId) {
        learningPlanItemMapper.delete(new LambdaQueryWrapper<LearningPlanItemEntity>()
                .eq(LearningPlanItemEntity::getDirectionId, directionId));
    }

    /**
     * Inserts one learning plan item.
     *
     * @param entity plan item
     */
    public void insertPlanItem(LearningPlanItemEntity entity) {
        learningPlanItemMapper.insert(entity);
    }
}
