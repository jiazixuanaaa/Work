package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.dto.JobQueryRequest;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.mapper.JobPostingMapper;
import com.example.boss.mapper.JobPostingSnapshotMapper;
import com.example.boss.mapper.JobSkillMapper;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * Data access facade for job postings, snapshots, and extracted skills.
 */
@Repository
public class JobPostingRepository {

    private final JobPostingMapper jobPostingMapper;

    private final JobPostingSnapshotMapper jobPostingSnapshotMapper;

    private final JobSkillMapper jobSkillMapper;

    /**
     * Creates the job posting repository.
     *
     * @param jobPostingMapper job posting mapper
     * @param jobPostingSnapshotMapper job snapshot mapper
     * @param jobSkillMapper job skill mapper
     */
    public JobPostingRepository(JobPostingMapper jobPostingMapper,
                                JobPostingSnapshotMapper jobPostingSnapshotMapper,
                                JobSkillMapper jobSkillMapper) {
        this.jobPostingMapper = jobPostingMapper;
        this.jobPostingSnapshotMapper = jobPostingSnapshotMapper;
        this.jobSkillMapper = jobSkillMapper;
    }

    /**
     * Pages job postings by direct job fields and optional candidate ids.
     *
     * @param pageNo page number starting from 1
     * @param pageSize page size
     * @param request query request
     * @param candidateJobIds optional candidate job ids from snapshot or skill filters
     * @return job posting page
     */
    public Page<JobPostingEntity> pageJobs(Integer pageNo,
                                           Integer pageSize,
                                           JobQueryRequest request,
                                           Set<Long> candidateJobIds) {
        if (candidateJobIds != null && candidateJobIds.isEmpty()) {
            Page<JobPostingEntity> emptyPage = Page.of(pageNo, pageSize);
            emptyPage.setTotal(0L);
            emptyPage.setRecords(List.of());
            return emptyPage;
        }
        LambdaQueryWrapper<JobPostingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(request.getPlatformId() != null, JobPostingEntity::getPlatformId, request.getPlatformId())
                .in(candidateJobIds != null, JobPostingEntity::getId, candidateJobIds)
                .like(StringUtils.hasText(request.getCity()), JobPostingEntity::getCity, trim(request.getCity()))
                .like(StringUtils.hasText(request.getKeyword()), JobPostingEntity::getTitle, trim(request.getKeyword()))
                .orderByDesc(JobPostingEntity::getLastSeenAt)
                .orderByDesc(JobPostingEntity::getId);
        return jobPostingMapper.selectPage(Page.of(pageNo, pageSize), wrapper);
    }

    /**
     * Gets a job posting by id.
     *
     * @param id job id
     * @return job posting, or null when absent
     */
    public JobPostingEntity getJobById(Long id) {
        return jobPostingMapper.selectById(id);
    }

    /**
     * Gets a job posting by platform and platform job id.
     *
     * @param platformId platform id
     * @param platformJobId job id from platform
     * @return job posting, or null when absent
     */
    public JobPostingEntity getJobByPlatformJobId(Long platformId, String platformJobId) {
        return jobPostingMapper.selectOne(new LambdaQueryWrapper<JobPostingEntity>()
                .eq(JobPostingEntity::getPlatformId, platformId)
                .eq(JobPostingEntity::getPlatformJobId, platformJobId));
    }

    /**
     * Inserts one job posting.
     *
     * @param entity job posting entity
     */
    public void insertJob(JobPostingEntity entity) {
        jobPostingMapper.insert(entity);
    }

    /**
     * Updates one job posting by id.
     *
     * @param entity job posting entity
     */
    public void updateJob(JobPostingEntity entity) {
        jobPostingMapper.updateById(entity);
    }

    /**
     * Lists snapshots by optional direction and date filters.
     *
     * @param directionId optional direction id
     * @param startDate optional start date
     * @param endDate optional end date
     * @return matching snapshots
     */
    public List<JobPostingSnapshotEntity> listSnapshotsByFilters(Long directionId,
                                                                 LocalDate startDate,
                                                                 LocalDate endDate) {
        LambdaQueryWrapper<JobPostingSnapshotEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(directionId != null, JobPostingSnapshotEntity::getDirectionId, directionId)
                .ge(startDate != null, JobPostingSnapshotEntity::getSnapshotDate, startDate)
                .le(endDate != null, JobPostingSnapshotEntity::getSnapshotDate, endDate)
                .orderByDesc(JobPostingSnapshotEntity::getSnapshotDate)
                .orderByDesc(JobPostingSnapshotEntity::getCreatedAt)
                .orderByDesc(JobPostingSnapshotEntity::getId);
        return jobPostingSnapshotMapper.selectList(wrapper);
    }

    /**
     * Gets one snapshot by the unique daily content key.
     *
     * @param jobId job id
     * @param snapshotDate snapshot date
     * @param contentHash content hash
     * @return snapshot, or null when absent
     */
    public JobPostingSnapshotEntity getSnapshotByUnique(Long jobId, LocalDate snapshotDate, String contentHash) {
        return jobPostingSnapshotMapper.selectOne(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .eq(JobPostingSnapshotEntity::getJobId, jobId)
                .eq(JobPostingSnapshotEntity::getSnapshotDate, snapshotDate)
                .eq(JobPostingSnapshotEntity::getContentHash, contentHash));
    }

    /**
     * Inserts one job posting snapshot.
     *
     * @param entity snapshot entity
     */
    public void insertSnapshot(JobPostingSnapshotEntity entity) {
        jobPostingSnapshotMapper.insert(entity);
    }

    /**
     * Lists snapshots by job ids.
     *
     * @param jobIds job ids
     * @return snapshots for these jobs
     */
    public List<JobPostingSnapshotEntity> listSnapshotsByJobIds(Collection<Long> jobIds) {
        if (jobIds.isEmpty()) {
            return List.of();
        }
        return jobPostingSnapshotMapper.selectList(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .in(JobPostingSnapshotEntity::getJobId, jobIds)
                .orderByDesc(JobPostingSnapshotEntity::getSnapshotDate)
                .orderByDesc(JobPostingSnapshotEntity::getCreatedAt)
                .orderByDesc(JobPostingSnapshotEntity::getId));
    }

    /**
     * Lists snapshots by snapshot ids.
     *
     * @param snapshotIds snapshot ids
     * @return matching snapshots
     */
    public List<JobPostingSnapshotEntity> listSnapshotsByIds(Collection<Long> snapshotIds) {
        if (snapshotIds.isEmpty()) {
            return List.of();
        }
        return jobPostingSnapshotMapper.selectList(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .in(JobPostingSnapshotEntity::getId, snapshotIds)
                .orderByDesc(JobPostingSnapshotEntity::getSnapshotDate)
                .orderByDesc(JobPostingSnapshotEntity::getCreatedAt)
                .orderByDesc(JobPostingSnapshotEntity::getId));
    }

    /**
     * Lists snapshots for one job.
     *
     * @param jobId job id
     * @return ordered snapshots
     */
    public List<JobPostingSnapshotEntity> listSnapshotsByJobId(Long jobId) {
        return jobPostingSnapshotMapper.selectList(new LambdaQueryWrapper<JobPostingSnapshotEntity>()
                .eq(JobPostingSnapshotEntity::getJobId, jobId)
                .orderByDesc(JobPostingSnapshotEntity::getSnapshotDate)
                .orderByDesc(JobPostingSnapshotEntity::getCreatedAt)
                .orderByDesc(JobPostingSnapshotEntity::getId));
    }

    /**
     * Lists skills by display or normalized name.
     *
     * @param skillName skill search text
     * @return matching skills
     */
    public List<JobSkillEntity> listSkillsByName(String skillName) {
        String keyword = trim(skillName);
        return jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .like(JobSkillEntity::getSkillName, keyword)
                .or()
                .like(JobSkillEntity::getNormalizedName, keyword.toLowerCase()));
    }

    /**
     * Lists skills extracted from one snapshot.
     *
     * @param snapshotId snapshot id
     * @return ordered skill rows
     */
    public List<JobSkillEntity> listSkillsBySnapshotId(Long snapshotId) {
        return jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId)
                .orderByDesc(JobSkillEntity::getConfidence)
                .orderByAsc(JobSkillEntity::getId));
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
