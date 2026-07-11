package com.example.boss.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.dto.JobDetailResponse;
import com.example.boss.dto.JobQueryRequest;
import com.example.boss.dto.JobSkillResponse;
import com.example.boss.dto.JobSnapshotResponse;
import com.example.boss.dto.JobSummaryResponse;
import com.example.boss.dto.PageResponse;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.SkillCategory;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.JobPostingRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.service.JobQueryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Default job query service backed by collected postings and snapshots.
 */
@Service
public class JobQueryServiceImpl implements JobQueryService {

    private static final Integer DEFAULT_PAGE_NO = 1;

    private static final Integer DEFAULT_PAGE_SIZE = 20;

    private static final Integer MAX_PAGE_SIZE = 100;

    private final JobPostingRepository jobPostingRepository;

    private final PlatformRepository platformRepository;

    private final DirectionRepository directionRepository;

    /**
     * Creates the job query service.
     *
     * @param jobPostingRepository job posting repository
     * @param platformRepository platform repository
     * @param directionRepository direction repository
     */
    public JobQueryServiceImpl(JobPostingRepository jobPostingRepository,
                               PlatformRepository platformRepository,
                               DirectionRepository directionRepository) {
        this.jobPostingRepository = jobPostingRepository;
        this.platformRepository = platformRepository;
        this.directionRepository = directionRepository;
    }

    @Override
    public PageResponse<JobSummaryResponse> page(JobQueryRequest request) {
        validatePageRequest(request);
        Set<Long> candidateJobIds = resolveCandidateJobIds(request);
        Page<JobPostingEntity> page = jobPostingRepository.pageJobs(
                normalizedPageNo(request),
                normalizedPageSize(request),
                request,
                candidateJobIds);
        List<JobPostingEntity> jobs = page.getRecords();
        Map<Long, JobPostingSnapshotEntity> latestSnapshotMap = latestSnapshotMap(
                jobPostingRepository.listSnapshotsByJobIds(jobs.stream()
                        .map(JobPostingEntity::getId)
                        .filter(Objects::nonNull)
                        .toList()),
                request.getDirectionId(),
                request.getStartDate(),
                request.getEndDate());
        Map<Long, JobPlatformEntity> platformMap = platformRepository.mapById();
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();

        return PageResponse.<JobSummaryResponse>builder()
                .records(jobs.stream()
                        .map(job -> toSummaryResponse(job, latestSnapshotMap.get(job.getId()), platformMap, directionMap))
                        .toList())
                .pageNo((int) page.getCurrent())
                .pageSize((int) page.getSize())
                .total(page.getTotal())
                .build();
    }

    @Override
    public JobDetailResponse detail(Long id) {
        JobPostingEntity job = jobPostingRepository.getJobById(id);
        if (job == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        List<JobPostingSnapshotEntity> snapshots = jobPostingRepository.listSnapshotsByJobId(id).stream()
                .filter(this::isResponseValidSnapshot)
                .toList();
        if (snapshots.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位快照不存在");
        }
        JobPostingSnapshotEntity latestSnapshot = snapshots.get(0);
        Map<Long, JobPlatformEntity> platformMap = platformRepository.mapById();
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();
        List<JobSkillResponse> skills = jobPostingRepository.listSkillsBySnapshotId(latestSnapshot.getId()).stream()
                .filter(this::isResponseValidSkill)
                .map(this::toSkillResponse)
                .toList();
        return toDetailResponse(job, latestSnapshot, snapshots, skills, platformMap, directionMap);
    }

    private Set<Long> resolveCandidateJobIds(JobQueryRequest request) {
        Set<Long> candidateJobIds = null;
        boolean hasSnapshotFilter = request.getDirectionId() != null
                || request.getStartDate() != null
                || request.getEndDate() != null;
        if (hasSnapshotFilter) {
            candidateJobIds = jobPostingRepository
                    .listSnapshotsByFilters(request.getDirectionId(), request.getStartDate(), request.getEndDate())
                    .stream()
                    .map(JobPostingSnapshotEntity::getJobId)
                    .collect(Collectors.toSet());
        }
        if (StringUtils.hasText(request.getSkillName())) {
            Set<Long> skillSnapshotIds = jobPostingRepository.listSkillsByName(request.getSkillName()).stream()
                    .map(JobSkillEntity::getSnapshotId)
                    .collect(Collectors.toSet());
            Set<Long> skillJobIds = jobPostingRepository.listSnapshotsByIds(skillSnapshotIds).stream()
                    .filter(snapshot -> matchesSnapshotFilter(snapshot,
                            request.getDirectionId(),
                            request.getStartDate(),
                            request.getEndDate()))
                    .map(JobPostingSnapshotEntity::getJobId)
                    .collect(Collectors.toSet());
            candidateJobIds = intersect(candidateJobIds, skillJobIds);
        }
        return candidateJobIds;
    }

    private Set<Long> intersect(Set<Long> base, Set<Long> next) {
        if (base == null) {
            return next;
        }
        Set<Long> result = new HashSet<>(base);
        result.retainAll(next);
        return result;
    }

    private Map<Long, JobPostingSnapshotEntity> latestSnapshotMap(Collection<JobPostingSnapshotEntity> snapshots,
                                                                  Long directionId,
                                                                  LocalDate startDate,
                                                                  LocalDate endDate) {
        return snapshots.stream()
                .filter(this::isResponseValidSnapshot)
                .filter(snapshot -> matchesSnapshotFilter(snapshot, directionId, startDate, endDate))
                .collect(Collectors.toMap(
                        JobPostingSnapshotEntity::getJobId,
                        Function.identity(),
                        (left, right) -> left));
    }

    private boolean matchesSnapshotFilter(JobPostingSnapshotEntity snapshot,
                                          Long directionId,
                                          LocalDate startDate,
                                          LocalDate endDate) {
        return snapshot != null
                && snapshot.getSnapshotDate() != null
                && (directionId == null || directionId.equals(snapshot.getDirectionId()))
                && (startDate == null || !snapshot.getSnapshotDate().isBefore(startDate))
                && (endDate == null || !snapshot.getSnapshotDate().isAfter(endDate));
    }

    private JobSummaryResponse toSummaryResponse(JobPostingEntity job,
                                                 JobPostingSnapshotEntity snapshot,
                                                 Map<Long, JobPlatformEntity> platformMap,
                                                 Map<Long, JobDirectionEntity> directionMap) {
        JobPlatformEntity platform = job.getPlatformId() == null ? null : platformMap.get(job.getPlatformId());
        JobDirectionEntity direction = snapshot == null || snapshot.getDirectionId() == null
                ? null
                : directionMap.get(snapshot.getDirectionId());
        return JobSummaryResponse.builder()
                .id(job.getId())
                .title(valueOrEmpty(job.getTitle()))
                .companyName(valueOrEmpty(job.getCompanyName()))
                .platformId(valueOrZero(job.getPlatformId()))
                .platformName(platform == null ? "" : valueOrEmpty(platform.getName()))
                .directionId(snapshot == null ? 0L : valueOrZero(snapshot.getDirectionId()))
                .directionName(direction == null ? "" : valueOrEmpty(direction.getName()))
                .city(valueOrEmpty(job.getCity()))
                .salaryText(valueOrEmpty(job.getSalaryText()))
                .salaryMin(job.getSalaryMin())
                .salaryMax(job.getSalaryMax())
                .experienceRequirement(valueOrEmpty(job.getExperienceRequirement()))
                .educationRequirement(valueOrEmpty(job.getEducationRequirement()))
                .detailUrl(valueOrEmpty(job.getDetailUrl()))
                .lastSeenAt(firstNonNull(job.getLastSeenAt(), job.getUpdatedAt(), job.getCreatedAt()))
                .build();
    }

    private JobDetailResponse toDetailResponse(JobPostingEntity job,
                                               JobPostingSnapshotEntity latestSnapshot,
                                               List<JobPostingSnapshotEntity> snapshots,
                                               List<JobSkillResponse> skills,
                                               Map<Long, JobPlatformEntity> platformMap,
                                               Map<Long, JobDirectionEntity> directionMap) {
        JobSummaryResponse summary = toSummaryResponse(job, latestSnapshot, platformMap, directionMap);
        return JobDetailResponse.builder()
                .id(summary.getId())
                .title(summary.getTitle())
                .companyName(summary.getCompanyName())
                .platformId(summary.getPlatformId())
                .platformName(summary.getPlatformName())
                .directionId(summary.getDirectionId())
                .directionName(summary.getDirectionName())
                .city(summary.getCity())
                .salaryText(summary.getSalaryText())
                .salaryMin(summary.getSalaryMin())
                .salaryMax(summary.getSalaryMax())
                .experienceRequirement(summary.getExperienceRequirement())
                .educationRequirement(summary.getEducationRequirement())
                .detailUrl(summary.getDetailUrl())
                .lastSeenAt(summary.getLastSeenAt())
                .latestSnapshot(toSnapshotResponse(latestSnapshot))
                .skills(skills)
                .snapshots(snapshots.stream().map(this::toSnapshotResponse).toList())
                .build();
    }

    private JobSnapshotResponse toSnapshotResponse(JobPostingSnapshotEntity snapshot) {
        return JobSnapshotResponse.builder()
                .id(snapshot.getId())
                .snapshotDate(snapshot.getSnapshotDate())
                .rawTitle(valueOrEmpty(snapshot.getRawTitle()))
                .rawDescription(valueOrEmpty(snapshot.getRawDescription()))
                .createdAt(snapshot.getCreatedAt())
                .build();
    }

    private JobSkillResponse toSkillResponse(JobSkillEntity skill) {
        return JobSkillResponse.builder()
                .id(skill.getId())
                .skillName(valueOrEmpty(skill.getSkillName()))
                .normalizedName(valueOrEmpty(skill.getNormalizedName()))
                .category(parseSkillCategory(skill.getCategory()))
                .confidence(boundedConfidence(skill.getConfidence()))
                .evidence(valueOrEmpty(skill.getEvidence()))
                .source(valueOrEmpty(skill.getSource()))
                .build();
    }

    private boolean isResponseValidSnapshot(JobPostingSnapshotEntity snapshot) {
        return snapshot != null
                && snapshot.getSnapshotDate() != null
                && snapshot.getCreatedAt() != null;
    }

    private boolean isResponseValidSkill(JobSkillEntity skill) {
        return skill != null
                && StringUtils.hasText(skill.getSkillName())
                && parseSkillCategory(skill.getCategory()) != null;
    }

    private SkillCategory parseSkillCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return null;
        }
        try {
            return SkillCategory.valueOf(category.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private BigDecimal boundedConfidence(BigDecimal value) {
        BigDecimal safeValue = value == null ? BigDecimal.ZERO : value;
        if (safeValue.compareTo(BigDecimal.ZERO) < 0) {
            safeValue = BigDecimal.ZERO;
        }
        if (safeValue.compareTo(BigDecimal.ONE) > 0) {
            safeValue = BigDecimal.ONE;
        }
        return safeValue.setScale(4, RoundingMode.HALF_UP);
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private Long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    private LocalDateTime firstNonNull(LocalDateTime first, LocalDateTime second, LocalDateTime third) {
        if (first != null) {
            return first;
        }
        if (second != null) {
            return second;
        }
        return third;
    }

    private void validatePageRequest(JobQueryRequest request) {
        if (normalizedPageNo(request) < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "pageNo 必须大于等于 1");
        }
        if (normalizedPageSize(request) < 1 || normalizedPageSize(request) > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "pageSize 必须在 1 到 100 之间");
        }
        if (request.getStartDate() != null
                && request.getEndDate() != null
                && request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 不能晚于 endDate");
        }
    }

    private Integer normalizedPageNo(JobQueryRequest request) {
        return request.getPageNo() == null ? DEFAULT_PAGE_NO : request.getPageNo();
    }

    private Integer normalizedPageSize(JobQueryRequest request) {
        return request.getPageSize() == null ? DEFAULT_PAGE_SIZE : request.getPageSize();
    }
}
