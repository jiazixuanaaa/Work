package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.entity.SkillCatalogEntity;
import com.example.boss.entity.SkillExtractionTaskEntity;
import com.example.boss.enums.SkillExtractionTaskStatus;
import com.example.boss.mapper.JobPostingMapper;
import com.example.boss.mapper.JobPostingSnapshotMapper;
import com.example.boss.mapper.JobSkillMapper;
import com.example.boss.mapper.SkillCatalogMapper;
import com.example.boss.mapper.SkillExtractionTaskMapper;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for AI skill extraction tasks and extracted skills.
 */
@Repository
public class SkillExtractionRepository {

    private final SkillExtractionTaskMapper skillExtractionTaskMapper;

    private final JobPostingSnapshotMapper jobPostingSnapshotMapper;

    private final JobPostingMapper jobPostingMapper;

    private final JobSkillMapper jobSkillMapper;

    private final SkillCatalogMapper skillCatalogMapper;

    /**
     * Creates the skill extraction repository.
     *
     * @param skillExtractionTaskMapper extraction task mapper
     * @param jobPostingSnapshotMapper job snapshot mapper
     * @param jobPostingMapper job posting mapper
     * @param jobSkillMapper job skill mapper
     * @param skillCatalogMapper skill catalog mapper
     */
    public SkillExtractionRepository(SkillExtractionTaskMapper skillExtractionTaskMapper,
                                     JobPostingSnapshotMapper jobPostingSnapshotMapper,
                                     JobPostingMapper jobPostingMapper,
                                     JobSkillMapper jobSkillMapper,
                                     SkillCatalogMapper skillCatalogMapper) {
        this.skillExtractionTaskMapper = skillExtractionTaskMapper;
        this.jobPostingSnapshotMapper = jobPostingSnapshotMapper;
        this.jobPostingMapper = jobPostingMapper;
        this.jobSkillMapper = jobSkillMapper;
        this.skillCatalogMapper = skillCatalogMapper;
    }

    /**
     * Gets one job snapshot by id.
     *
     * @param snapshotId snapshot id
     * @return snapshot entity, or null when absent
     */
    public JobPostingSnapshotEntity getSnapshot(Long snapshotId) {
        return jobPostingSnapshotMapper.selectById(snapshotId);
    }

    /**
     * Gets one job posting by id.
     *
     * @param jobId job posting id
     * @return job posting entity, or null when absent
     */
    public JobPostingEntity getJob(Long jobId) {
        return jobPostingMapper.selectById(jobId);
    }

    /**
     * Lists job snapshot ids that still need extraction for one model and prompt version.
     *
     * @param model LLM model name
     * @param promptVersion extraction prompt version
     * @param limit maximum candidate count
     * @return extraction candidate snapshot ids
     */
    public List<Long> listExtractionCandidateSnapshotIds(String model, String promptVersion, int limit) {
        return jobPostingSnapshotMapper.selectExtractionCandidateSnapshotIds(model, promptVersion, Math.max(limit, 1));
    }

    /**
     * Finds one extraction task by unique snapshot, model, and prompt version.
     *
     * @param snapshotId snapshot id
     * @param model model name
     * @param promptVersion prompt version
     * @return task entity, or null when absent
     */
    public SkillExtractionTaskEntity getTask(Long snapshotId, String model, String promptVersion) {
        return skillExtractionTaskMapper.selectOne(new LambdaQueryWrapper<SkillExtractionTaskEntity>()
                .eq(SkillExtractionTaskEntity::getSnapshotId, snapshotId)
                .eq(SkillExtractionTaskEntity::getModel, model)
                .eq(SkillExtractionTaskEntity::getPromptVersion, promptVersion));
    }

    /**
     * Finds the first successful task with the same input hash.
     *
     * @param inputHash input hash
     * @return successful task, or null when absent
     */
    public SkillExtractionTaskEntity getSuccessfulTaskByInputHash(String inputHash) {
        return skillExtractionTaskMapper.selectOne(new LambdaQueryWrapper<SkillExtractionTaskEntity>()
                .eq(SkillExtractionTaskEntity::getInputHash, inputHash)
                .eq(SkillExtractionTaskEntity::getStatus, SkillExtractionTaskStatus.SUCCESS.name())
                .orderByAsc(SkillExtractionTaskEntity::getId)
                .last("limit 1"));
    }

    /**
     * Inserts one extraction task.
     *
     * @param entity extraction task entity
     */
    public void insertTask(SkillExtractionTaskEntity entity) {
        skillExtractionTaskMapper.insert(entity);
    }

    /**
     * Updates one extraction task by id.
     *
     * @param entity extraction task entity
     */
    public void updateTask(SkillExtractionTaskEntity entity) {
        skillExtractionTaskMapper.updateById(entity);
    }

    /**
     * Deletes extracted skills for one snapshot.
     *
     * @param snapshotId snapshot id
     */
    public void deleteSkillsBySnapshotId(Long snapshotId) {
        jobSkillMapper.delete(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId));
    }

    /**
     * Lists extracted skills for one snapshot.
     *
     * @param snapshotId snapshot id
     * @return extracted skills
     */
    public List<JobSkillEntity> listSkillsBySnapshotId(Long snapshotId) {
        return jobSkillMapper.selectList(new LambdaQueryWrapper<JobSkillEntity>()
                .eq(JobSkillEntity::getSnapshotId, snapshotId)
                .orderByAsc(JobSkillEntity::getId));
    }

    /**
     * Inserts one extracted skill.
     *
     * @param entity job skill entity
     */
    public void insertSkill(JobSkillEntity entity) {
        jobSkillMapper.insert(entity);
    }

    /**
     * Lists enabled standard skills.
     *
     * @return enabled skill catalog rows
     */
    public List<SkillCatalogEntity> listEnabledSkills() {
        return skillCatalogMapper.selectList(new LambdaQueryWrapper<SkillCatalogEntity>()
                .eq(SkillCatalogEntity::getEnabled, Boolean.TRUE)
                .orderByAsc(SkillCatalogEntity::getNormalizedName)
                .orderByAsc(SkillCatalogEntity::getId));
    }
}
