package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.entity.CollectionTaskEntity;
import com.example.boss.entity.CollectionTaskRunEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.mapper.CollectionTaskMapper;
import com.example.boss.mapper.CollectionTaskRunMapper;
import com.example.boss.mapper.JobPostingSnapshotMapper;
import com.example.boss.mapper.LearningRecommendationMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for dashboard aggregate inputs.
 */
@Repository
public class DashboardRepository {

    private static final BigDecimal HIGH_PRIORITY_THRESHOLD = BigDecimal.valueOf(80);

    private final JobPostingSnapshotMapper jobPostingSnapshotMapper;

    private final CollectionTaskRunMapper collectionTaskRunMapper;

    private final CollectionTaskMapper collectionTaskMapper;

    private final LearningRecommendationMapper learningRecommendationMapper;

    /**
     * Creates the dashboard repository.
     *
     * @param jobPostingSnapshotMapper job snapshot mapper
     * @param collectionTaskRunMapper task run mapper
     * @param collectionTaskMapper task mapper
     * @param learningRecommendationMapper learning recommendation mapper
     */
    public DashboardRepository(JobPostingSnapshotMapper jobPostingSnapshotMapper,
                               CollectionTaskRunMapper collectionTaskRunMapper,
                               CollectionTaskMapper collectionTaskMapper,
                               LearningRecommendationMapper learningRecommendationMapper) {
        this.jobPostingSnapshotMapper = jobPostingSnapshotMapper;
        this.collectionTaskRunMapper = collectionTaskRunMapper;
        this.collectionTaskMapper = collectionTaskMapper;
        this.learningRecommendationMapper = learningRecommendationMapper;
    }

    /**
     * Lists snapshots by optional direction and date range.
     *
     * @param directionId optional direction id
     * @param startDate start date
     * @param endDate end date
     * @return matching snapshots
     */
    public List<JobPostingSnapshotEntity> listSnapshots(Long directionId, LocalDate startDate, LocalDate endDate) {
        return jobPostingSnapshotMapper.selectList(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .eq(directionId != null, JobPostingSnapshotEntity::getDirectionId, directionId)
                .ge(JobPostingSnapshotEntity::getSnapshotDate, startDate)
                .le(JobPostingSnapshotEntity::getSnapshotDate, endDate)
                .orderByAsc(JobPostingSnapshotEntity::getDirectionId)
                .orderByAsc(JobPostingSnapshotEntity::getSnapshotDate)
                .orderByAsc(JobPostingSnapshotEntity::getId));
    }

    /**
     * Lists task runs by ids.
     *
     * @param runIds task run ids
     * @return matching task runs
     */
    public List<CollectionTaskRunEntity> listTaskRunsByIds(Collection<Long> runIds) {
        if (runIds.isEmpty()) {
            return List.of();
        }
        return collectionTaskRunMapper.selectList(new LambdaQueryWrapper<CollectionTaskRunEntity>()
                .in(CollectionTaskRunEntity::getId, runIds));
    }

    /**
     * Gets the most recently created collection task.
     *
     * @return latest task, or null when no task exists
     */
    public CollectionTaskEntity latestTask() {
        Page<CollectionTaskEntity> page = collectionTaskMapper.selectPage(
                Page.of(1, 1),
                new LambdaQueryWrapper<CollectionTaskEntity>()
                        .orderByDesc(CollectionTaskEntity::getCreatedAt)
                        .orderByDesc(CollectionTaskEntity::getId));
        return page.getRecords().isEmpty() ? null : page.getRecords().get(0);
    }

    /**
     * Counts high-priority learning recommendations in a statistic range.
     *
     * @param directionId optional direction id
     * @param startDate start date
     * @param endDate end date
     * @return count of recommendations with priority score at least 80
     */
    public Long countHighPriorityRecommendations(Long directionId, LocalDate startDate, LocalDate endDate) {
        return learningRecommendationMapper.selectCount(new LambdaQueryWrapper<LearningRecommendationEntity>()
                .eq(directionId != null, LearningRecommendationEntity::getDirectionId, directionId)
                .ge(LearningRecommendationEntity::getStatStartDate, startDate)
                .le(LearningRecommendationEntity::getStatEndDate, endDate)
                .ge(LearningRecommendationEntity::getPriorityScore, HIGH_PRIORITY_THRESHOLD));
    }
}
