package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.mapper.DailySkillStatMapper;
import com.example.boss.mapper.JobPostingMapper;
import com.example.boss.mapper.JobPostingSnapshotMapper;
import com.example.boss.mapper.JobSkillMapper;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for market skill statistics.
 */
@Repository
public class SkillRepository {

    private static final Long ALL_PLATFORM_ID = 0L;

    private final DailySkillStatMapper dailySkillStatMapper;

    private final JobPostingSnapshotMapper jobPostingSnapshotMapper;

    private final JobPostingMapper jobPostingMapper;

    private final JobSkillMapper jobSkillMapper;

    /**
     * Creates the skill repository.
     *
     * @param dailySkillStatMapper daily skill statistic mapper
     * @param jobPostingSnapshotMapper job snapshot mapper
     * @param jobPostingMapper job posting mapper
     * @param jobSkillMapper job skill mapper
     */
    public SkillRepository(DailySkillStatMapper dailySkillStatMapper,
                           JobPostingSnapshotMapper jobPostingSnapshotMapper,
                           JobPostingMapper jobPostingMapper,
                           JobSkillMapper jobSkillMapper) {
        this.dailySkillStatMapper = dailySkillStatMapper;
        this.jobPostingSnapshotMapper = jobPostingSnapshotMapper;
        this.jobPostingMapper = jobPostingMapper;
        this.jobSkillMapper = jobSkillMapper;
    }

    /**
     * Lists skill statistics by required direction and date range.
     *
     * @param directionId direction id
     * @param platformId optional platform id; null means all platforms
     * @param startDate start date
     * @param endDate end date
     * @param category optional skill category
     * @return matching daily statistics
     */
    public List<DailySkillStatEntity> listStats(Long directionId,
                                                Long platformId,
                                                LocalDate startDate,
                                                LocalDate endDate,
                                                SkillCategory category) {
        return dailySkillStatMapper.selectList(baseWrapper(directionId, platformId, startDate, endDate, category)
                .orderByAsc(DailySkillStatEntity::getStatDate)
                .orderByAsc(DailySkillStatEntity::getRankNo)
                .orderByAsc(DailySkillStatEntity::getId));
    }

    /**
     * Lists skill statistics for the requested normalized names.
     *
     * @param directionId direction id
     * @param platformId optional platform id; null means all platforms
     * @param startDate start date
     * @param endDate end date
     * @param normalizedNames normalized skill names
     * @return matching daily statistics
     */
    public List<DailySkillStatEntity> listStatsByNormalizedNames(Long directionId,
                                                                 Long platformId,
                                                                 LocalDate startDate,
                                                                 LocalDate endDate,
                                                                 Collection<String> normalizedNames) {
        if (normalizedNames.isEmpty()) {
            return List.of();
        }
        return dailySkillStatMapper.selectList(baseWrapper(directionId, platformId, startDate, endDate, null)
                .in(DailySkillStatEntity::getNormalizedName, normalizedNames)
                .orderByAsc(DailySkillStatEntity::getNormalizedName)
                .orderByAsc(DailySkillStatEntity::getStatDate));
    }

    /**
     * Lists all-platform dashboard statistics by optional direction.
     *
     * @param directionId optional direction id
     * @param startDate start date
     * @param endDate end date
     * @return matching all-platform statistics
     */
    public List<DailySkillStatEntity> listAllPlatformStats(Long directionId, LocalDate startDate, LocalDate endDate) {
        return dailySkillStatMapper.selectList(new LambdaQueryWrapper<DailySkillStatEntity>()
                .eq(directionId != null, DailySkillStatEntity::getDirectionId, directionId)
                .eq(DailySkillStatEntity::getPlatformId, ALL_PLATFORM_ID)
                .ge(DailySkillStatEntity::getStatDate, startDate)
                .le(DailySkillStatEntity::getStatDate, endDate)
                .orderByAsc(DailySkillStatEntity::getDirectionId)
                .orderByAsc(DailySkillStatEntity::getStatDate)
                .orderByAsc(DailySkillStatEntity::getRankNo)
                .orderByAsc(DailySkillStatEntity::getId));
    }

    /**
     * Lists platform-specific dashboard statistics by optional direction.
     *
     * @param directionId optional direction id
     * @param startDate start date
     * @param endDate end date
     * @return matching platform-specific statistics
     */
    public List<DailySkillStatEntity> listPlatformStats(Long directionId, LocalDate startDate, LocalDate endDate) {
        return dailySkillStatMapper.selectList(new LambdaQueryWrapper<DailySkillStatEntity>()
                .eq(directionId != null, DailySkillStatEntity::getDirectionId, directionId)
                .gt(DailySkillStatEntity::getPlatformId, ALL_PLATFORM_ID)
                .ge(DailySkillStatEntity::getStatDate, startDate)
                .le(DailySkillStatEntity::getStatDate, endDate)
                .orderByAsc(DailySkillStatEntity::getPlatformId)
                .orderByAsc(DailySkillStatEntity::getStatDate)
                .orderByAsc(DailySkillStatEntity::getRankNo)
                .orderByAsc(DailySkillStatEntity::getId));
    }

    /**
     * Lists job snapshots for one direction and statistic date.
     *
     * @param directionId direction id
     * @param statDate statistic date
     * @return matching snapshots
     */
    public List<JobPostingSnapshotEntity> listSnapshots(Long directionId, LocalDate statDate) {
        return jobPostingSnapshotMapper.selectList(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .eq(JobPostingSnapshotEntity::getDirectionId, directionId)
                .eq(JobPostingSnapshotEntity::getSnapshotDate, statDate)
                .orderByAsc(JobPostingSnapshotEntity::getId));
    }

    /**
     * Lists job postings by ids.
     *
     * @param jobIds job ids
     * @return matching job postings
     */
    public List<JobPostingEntity> listJobsByIds(Collection<Long> jobIds) {
        if (jobIds.isEmpty()) {
            return List.of();
        }
        return jobPostingMapper.selectList(new LambdaQueryWrapper<JobPostingEntity>()
                .in(JobPostingEntity::getId, jobIds));
    }

    /**
     * Lists extracted job skills by snapshot ids.
     *
     * @param snapshotIds snapshot ids
     * @return matching job skills
     */
    public List<JobSkillEntity> listSkillsBySnapshotIds(Collection<Long> snapshotIds) {
        if (snapshotIds.isEmpty()) {
            return List.of();
        }
        return jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .in(JobSkillEntity::getSnapshotId, snapshotIds)
                .orderByAsc(JobSkillEntity::getNormalizedName)
                .orderByAsc(JobSkillEntity::getSnapshotId)
                .orderByAsc(JobSkillEntity::getId));
    }

    /**
     * Deletes existing statistics for one exact statistic scope.
     *
     * @param statDate statistic date
     * @param directionId direction id
     * @param platformId platform id, 0 means all platforms
     */
    public void deleteStats(LocalDate statDate, Long directionId, Long platformId) {
        dailySkillStatMapper.delete(new LambdaQueryWrapper<DailySkillStatEntity>()
                .eq(DailySkillStatEntity::getStatDate, statDate)
                .eq(DailySkillStatEntity::getDirectionId, directionId)
                .eq(DailySkillStatEntity::getPlatformId, platformId));
    }

    /**
     * Inserts one daily skill statistic row.
     *
     * @param entity daily skill statistic entity
     */
    public void insertStat(DailySkillStatEntity entity) {
        dailySkillStatMapper.insert(entity);
    }

    private LambdaQueryWrapper<DailySkillStatEntity> baseWrapper(Long directionId,
                                                                 Long platformId,
                                                                 LocalDate startDate,
                                                                 LocalDate endDate,
                                                                 SkillCategory category) {
        return new LambdaQueryWrapper<DailySkillStatEntity>()
                .eq(DailySkillStatEntity::getDirectionId, directionId)
                .eq(DailySkillStatEntity::getPlatformId, platformId == null ? ALL_PLATFORM_ID : platformId)
                .ge(DailySkillStatEntity::getStatDate, startDate)
                .le(DailySkillStatEntity::getStatDate, endDate)
                .eq(category != null, DailySkillStatEntity::getCategory, category == null ? null : category.name());
    }
}
