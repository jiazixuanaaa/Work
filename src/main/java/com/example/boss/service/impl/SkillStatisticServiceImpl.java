package com.example.boss.service.impl;

import com.example.boss.domain.SkillStatisticAggregator;
import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.repository.SkillRepository;
import com.example.boss.service.SkillStatisticService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default skill statistic service using extracted job skills and job snapshots.
 */
@Service
public class SkillStatisticServiceImpl implements SkillStatisticService {

    private static final Long ALL_PLATFORM_ID = 0L;

    private final SkillRepository skillRepository;

    private final DirectionRepository directionRepository;

    private final PlatformRepository platformRepository;

    /**
     * Creates the skill statistic service.
     *
     * @param skillRepository skill repository
     * @param directionRepository direction repository
     * @param platformRepository platform repository
     */
    public SkillStatisticServiceImpl(SkillRepository skillRepository,
                                     DirectionRepository directionRepository,
                                     PlatformRepository platformRepository) {
        this.skillRepository = skillRepository;
        this.directionRepository = directionRepository;
        this.platformRepository = platformRepository;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<DailySkillStatEntity> generateDailyStats(LocalDate statDate, Long directionId, Long platformId) {
        validateRequest(statDate, directionId, platformId);
        requireDirection(directionId);
        if (!ALL_PLATFORM_ID.equals(platformId)) {
            requirePlatform(platformId);
        }

        List<JobPostingSnapshotEntity> snapshots = validSnapshots(skillRepository.listSnapshots(directionId, statDate));
        Map<Long, JobPostingSnapshotEntity> snapshotById = mapSnapshotsById(snapshots);
        Set<Long> jobIds = snapshots.stream()
                .map(JobPostingSnapshotEntity::getJobId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, JobPostingEntity> jobById = mapJobsById(skillRepository.listJobsByIds(jobIds));
        Set<Long> scopedSnapshotIds = snapshots.stream()
                .filter(snapshot -> jobById.containsKey(snapshot.getJobId()))
                .filter(snapshot -> matchesPlatform(snapshot, jobById, platformId))
                .map(JobPostingSnapshotEntity::getId)
                .collect(Collectors.toSet());
        List<JobPostingSnapshotEntity> scopedSnapshots = snapshots.stream()
                .filter(snapshot -> scopedSnapshotIds.contains(snapshot.getId()))
                .toList();
        List<JobSkillEntity> skills = skillRepository.listSkillsBySnapshotIds(scopedSnapshots.stream()
                .map(JobPostingSnapshotEntity::getId)
                .collect(Collectors.toSet()));

        skillRepository.deleteStats(statDate, directionId, platformId);
        if (skills.isEmpty()) {
            return List.of();
        }

        List<DailySkillStatEntity> stats = SkillStatisticAggregator.aggregate(
                statDate,
                directionId,
                platformId,
                skills,
                snapshotById,
                jobById);
        for (DailySkillStatEntity stat : stats) {
            skillRepository.insertStat(stat);
        }
        return stats;
    }

    /**
     * Keeps only snapshots that can be safely used to join skills and jobs.
     *
     * @param snapshots raw snapshot rows
     * @return snapshots with non-null id and job id
     */
    private List<JobPostingSnapshotEntity> validSnapshots(List<JobPostingSnapshotEntity> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return List.of();
        }
        return snapshots.stream()
                .filter(snapshot -> snapshot != null && snapshot.getId() != null && snapshot.getJobId() != null)
                .toList();
    }

    /**
     * Builds a snapshot map and keeps the first row when dirty data contains duplicate ids.
     *
     * @param snapshots valid snapshot rows
     * @return snapshots keyed by id
     */
    private Map<Long, JobPostingSnapshotEntity> mapSnapshotsById(List<JobPostingSnapshotEntity> snapshots) {
        return snapshots.stream()
                .collect(Collectors.toMap(
                        JobPostingSnapshotEntity::getId,
                        Function.identity(),
                        (left, right) -> left));
    }

    /**
     * Builds a job map and ignores rows that cannot be addressed by id.
     *
     * @param jobs raw job rows
     * @return jobs keyed by id
     */
    private Map<Long, JobPostingEntity> mapJobsById(List<JobPostingEntity> jobs) {
        if (jobs == null || jobs.isEmpty()) {
            return Map.of();
        }
        return jobs.stream()
                .filter(job -> job != null && job.getId() != null)
                .collect(Collectors.toMap(
                        JobPostingEntity::getId,
                        Function.identity(),
                        (left, right) -> left));
    }

    /**
     * Checks whether a snapshot belongs to the requested platform scope.
     *
     * @param snapshot snapshot row
     * @param jobById jobs keyed by id
     * @param platformId requested platform id, where 0 means all platforms
     * @return true when the snapshot is in scope
     */
    private boolean matchesPlatform(JobPostingSnapshotEntity snapshot,
                                    Map<Long, JobPostingEntity> jobById,
                                    Long platformId) {
        if (ALL_PLATFORM_ID.equals(platformId)) {
            return true;
        }
        JobPostingEntity job = jobById.get(snapshot.getJobId());
        return job != null && platformId.equals(job.getPlatformId());
    }

    private void validateRequest(LocalDate statDate, Long directionId, Long platformId) {
        if (statDate == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "statDate 必填");
        }
        if (directionId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "directionId 必填");
        }
        if (platformId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "platformId 必填");
        }
        if (platformId < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "platformId 不能小于 0");
        }
    }

    private void requireDirection(Long directionId) {
        JobDirectionEntity direction = directionRepository.getById(directionId);
        if (direction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位方向不存在");
        }
    }

    private void requirePlatform(Long platformId) {
        JobPlatformEntity platform = platformRepository.getById(platformId);
        if (platform == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "招聘平台不存在");
        }
    }

}
