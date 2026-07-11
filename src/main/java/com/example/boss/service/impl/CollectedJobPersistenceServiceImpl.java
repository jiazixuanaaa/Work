package com.example.boss.service.impl;

import com.example.boss.domain.CollectedJobItem;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.JobPostingRepository;
import com.example.boss.service.CollectedJobPersistenceService;
import com.example.boss.service.SkillExtractionService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Default persistence service for collected job items.
 */
@Service
public class CollectedJobPersistenceServiceImpl implements CollectedJobPersistenceService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CollectedJobPersistenceServiceImpl.class);

    private static final int PLATFORM_JOB_ID_MAX_LENGTH = 128;

    private static final int TITLE_MAX_LENGTH = 200;

    private static final int COMPANY_NAME_MAX_LENGTH = 200;

    private static final int CITY_MAX_LENGTH = 64;

    private static final int SALARY_TEXT_MAX_LENGTH = 100;

    private static final int REQUIREMENT_MAX_LENGTH = 100;

    private static final int DETAIL_URL_MAX_LENGTH = 1000;

    private static final int CONTENT_HASH_MAX_LENGTH = 64;

    private final JobPostingRepository jobPostingRepository;

    private final SkillExtractionService skillExtractionService;

    /**
     * Creates the collected job persistence service.
     *
     * @param jobPostingRepository job posting repository
     * @param skillExtractionService skill extraction service
     */
    public CollectedJobPersistenceServiceImpl(JobPostingRepository jobPostingRepository,
                                              SkillExtractionService skillExtractionService) {
        this.jobPostingRepository = jobPostingRepository;
        this.skillExtractionService = skillExtractionService;
    }

    @Override
    public int saveCollectedJobs(Long platformId,
                                 Long directionId,
                                 Long taskRunId,
                                 LocalDate snapshotDate,
                                 List<CollectedJobItem> items) {
        validateContext(platformId, directionId, taskRunId, snapshotDate);
        if (items == null || items.isEmpty()) {
            return 0;
        }

        int savedCount = 0;
        for (CollectedJobItem item : items) {
            if (item == null) {
                continue;
            }
            JobPostingSnapshotEntity snapshot = saveOneCollectedJob(platformId, directionId, taskRunId, snapshotDate, item);
            if (snapshot != null) {
                savedCount++;
                skillExtractionService.queueSnapshot(snapshot.getId());
            }
        }
        return savedCount;
    }

    /**
     * Saves one collected job item and skips only validation-invalid platform rows.
     *
     * @param platformId platform id
     * @param directionId direction id
     * @param taskRunId collection task run id
     * @param snapshotDate snapshot date
     * @param item collected job item
     * @return inserted snapshot, null when duplicate or validation-invalid
     */
    private JobPostingSnapshotEntity saveOneCollectedJob(Long platformId,
                                                         Long directionId,
                                                         Long taskRunId,
                                                         LocalDate snapshotDate,
                                                         CollectedJobItem item) {
        try {
            JobPostingEntity job = upsertJob(platformId, item);
            return insertSnapshotIfAbsent(job.getId(), directionId, taskRunId, snapshotDate, item);
        } catch (BusinessException exception) {
            if (exception.getErrorCode() == ErrorCode.VALIDATION_FAILED) {
                LOGGER.warn("Skip invalid collected job item for platform {}, task run {}: {}",
                        platformId,
                        taskRunId,
                        exception.getMessage());
                return null;
            }
            throw exception;
        }
    }

    private void validateContext(Long platformId, Long directionId, Long taskRunId, LocalDate snapshotDate) {
        if (platformId == null || directionId == null || taskRunId == null || snapshotDate == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "采集结果落库缺少平台、方向、明细任务或快照日期");
        }
    }

    private JobPostingEntity upsertJob(Long platformId, CollectedJobItem item) {
        String platformJobId = requiredText(item.getPlatformJobId(), "platformJobId", PLATFORM_JOB_ID_MAX_LENGTH);
        LocalDateTime now = LocalDateTime.now();
        JobPostingEntity existing = jobPostingRepository.getJobByPlatformJobId(platformId, platformJobId);
        if (existing == null) {
            JobPostingEntity entity = new JobPostingEntity();
            entity.setPlatformId(platformId);
            entity.setPlatformJobId(platformJobId);
            fillLatestJobFields(entity, item, now);
            entity.setFirstSeenAt(now);
            entity.setCreatedAt(now);
            jobPostingRepository.insertJob(entity);
            return entity;
        }

        fillLatestJobFields(existing, item, now);
        jobPostingRepository.updateJob(existing);
        return existing;
    }

    private void fillLatestJobFields(JobPostingEntity entity, CollectedJobItem item, LocalDateTime now) {
        entity.setTitle(requiredText(item.getTitle(), "title", TITLE_MAX_LENGTH));
        entity.setCompanyName(requiredText(item.getCompanyName(), "companyName", COMPANY_NAME_MAX_LENGTH));
        entity.setCity(optionalText(item.getCity(), CITY_MAX_LENGTH));
        entity.setSalaryText(optionalText(item.getSalaryText(), SALARY_TEXT_MAX_LENGTH));
        entity.setSalaryMin(item.getSalaryMin());
        entity.setSalaryMax(item.getSalaryMax());
        entity.setExperienceRequirement(optionalText(item.getExperienceRequirement(), REQUIREMENT_MAX_LENGTH));
        entity.setEducationRequirement(optionalText(item.getEducationRequirement(), REQUIREMENT_MAX_LENGTH));
        entity.setDetailUrl(requiredText(item.getDetailUrl(), "detailUrl", DETAIL_URL_MAX_LENGTH));
        entity.setPublishTime(item.getPublishTime());
        entity.setLastSeenAt(now);
        entity.setContentHash(contentHash(item));
        entity.setUpdatedAt(now);
    }

    private JobPostingSnapshotEntity insertSnapshotIfAbsent(Long jobId,
                                                            Long directionId,
                                                            Long taskRunId,
                                                            LocalDate snapshotDate,
                                                            CollectedJobItem item) {
        String contentHash = contentHash(item);
        JobPostingSnapshotEntity existing = jobPostingRepository.getSnapshotByUnique(jobId, snapshotDate, contentHash);
        if (existing != null) {
            return null;
        }

        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setJobId(jobId);
        entity.setTaskRunId(taskRunId);
        entity.setDirectionId(directionId);
        entity.setSnapshotDate(snapshotDate);
        entity.setRawTitle(requiredText(item.getTitle(), "title", TITLE_MAX_LENGTH));
        entity.setRawDescription(optionalText(item.getRawDescription(), Integer.MAX_VALUE));
        entity.setRawJson(StringUtils.hasText(item.getRawJson()) ? item.getRawJson().trim() : "{}");
        entity.setContentHash(contentHash);
        entity.setCreatedAt(LocalDateTime.now());
        jobPostingRepository.insertSnapshot(entity);
        return entity;
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "采集岗位缺少必填字段: " + fieldName);
        }
        return truncate(value.trim(), maxLength);
    }

    private String optionalText(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return truncate(value.trim(), maxLength);
    }

    private String contentHash(CollectedJobItem item) {
        if (StringUtils.hasText(item.getContentHash())) {
            return truncate(item.getContentHash().trim(), CONTENT_HASH_MAX_LENGTH);
        }
        String raw = String.join("\n",
                nullToEmpty(item.getPlatformJobId()),
                nullToEmpty(item.getTitle()),
                nullToEmpty(item.getCompanyName()),
                nullToEmpty(item.getCity()),
                nullToEmpty(item.getSalaryText()),
                nullToEmpty(item.getExperienceRequirement()),
                nullToEmpty(item.getEducationRequirement()),
                nullToEmpty(item.getDetailUrl()),
                nullToEmpty(item.getRawDescription()),
                nullToEmpty(item.getRawJson()));
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(messageDigest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "计算岗位内容哈希失败");
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
