package com.example.boss.service.impl;

import com.example.boss.client.LlmClient;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.SanitizedExtractedSkill;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.domain.SkillExtractionResultSanitizer;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.entity.SkillCatalogEntity;
import com.example.boss.entity.SkillExtractionTaskEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.SkillExtractionTaskStatus;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.SkillExtractionRepository;
import com.example.boss.service.SkillExtractionService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HexFormat;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Default skill extraction service backed by an LLM client.
 */
@Service
public class SkillExtractionServiceImpl implements SkillExtractionService {

    private static final String PROMPT_VERSION = "v1";

    private static final String SKILL_SOURCE_AI = "AI";

    private static final String SKILL_SOURCE_CACHE = "AI_CACHE";

    private static final int MAX_ERROR_MESSAGE_LENGTH = 1000;

    private final LlmClient llmClient;

    private final SkillExtractionRepository skillExtractionRepository;

    private final DirectionRepository directionRepository;

    /**
     * Creates the skill extraction service.
     *
     * @param llmClient LLM client
     * @param skillExtractionRepository skill extraction repository
     * @param directionRepository direction repository
     */
    public SkillExtractionServiceImpl(LlmClient llmClient,
                                      SkillExtractionRepository skillExtractionRepository,
                                      DirectionRepository directionRepository) {
        this.llmClient = llmClient;
        this.skillExtractionRepository = skillExtractionRepository;
        this.directionRepository = directionRepository;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SkillExtractionTaskEntity queueSnapshot(Long snapshotId) {
        if (snapshotId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "snapshotId 必填");
        }
        LlmSkillExtractionInput input = buildInputForSnapshot(snapshotId);
        return prepareTask(snapshotId, hashInput(input));
    }

    @Override
    public List<Long> listPendingSnapshotIds(int limit) {
        return skillExtractionRepository.listExtractionCandidateSnapshotIds(
                llmClient.model(),
                PROMPT_VERSION,
                limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SkillExtractionTaskEntity extractSnapshot(Long snapshotId) {
        if (snapshotId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "snapshotId 必填");
        }
        LlmSkillExtractionInput input = buildInputForSnapshot(snapshotId);
        String inputHash = hashInput(input);
        SkillExtractionTaskEntity task = prepareTask(snapshotId, inputHash);
        if (SkillExtractionTaskStatus.SUCCESS.name().equals(task.getStatus())) {
            return task;
        }

        SkillExtractionTaskEntity cachedTask = skillExtractionRepository.getSuccessfulTaskByInputHash(inputHash);
        if (cachedTask != null && !snapshotId.equals(cachedTask.getSnapshotId())) {
            copySkills(cachedTask.getSnapshotId(), snapshotId);
            markSuccess(task);
            return task;
        }

        markRunning(task);
        try {
            SkillExtractionResult result = llmClient.extractSkills(input);
            writeSkills(snapshotId, result);
            markSuccess(task);
        } catch (RuntimeException exception) {
            markFailed(task, exception.getMessage());
        }
        return task;
    }

    private LlmSkillExtractionInput buildInputForSnapshot(Long snapshotId) {
        JobPostingSnapshotEntity snapshot = requireSnapshot(snapshotId);
        JobPostingEntity job = requireJob(snapshot.getJobId());
        JobDirectionEntity direction = requireDirection(snapshot.getDirectionId());
        return buildInput(snapshot, job, direction);
    }

    private SkillExtractionTaskEntity prepareTask(Long snapshotId, String inputHash) {
        SkillExtractionTaskEntity existing = skillExtractionRepository.getTask(snapshotId, llmClient.model(), PROMPT_VERSION);
        if (existing != null) {
            if (!SkillExtractionTaskStatus.SUCCESS.name().equals(existing.getStatus())) {
                markPending(existing, inputHash);
            }
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        SkillExtractionTaskEntity entity = new SkillExtractionTaskEntity();
        entity.setSnapshotId(snapshotId);
        entity.setProvider(llmClient.provider());
        entity.setModel(llmClient.model());
        entity.setPromptVersion(PROMPT_VERSION);
        entity.setInputHash(inputHash);
        entity.setStatus(SkillExtractionTaskStatus.PENDING.name());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        skillExtractionRepository.insertTask(entity);
        return entity;
    }

    private void markPending(SkillExtractionTaskEntity task, String inputHash) {
        LocalDateTime now = LocalDateTime.now();
        task.setInputHash(inputHash);
        task.setStatus(SkillExtractionTaskStatus.PENDING.name());
        task.setErrorMessage(null);
        task.setStartedAt(null);
        task.setFinishedAt(null);
        task.setUpdatedAt(now);
        skillExtractionRepository.updateTask(task);
    }

    private void markRunning(SkillExtractionTaskEntity task) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(SkillExtractionTaskStatus.RUNNING.name());
        task.setErrorMessage(null);
        task.setStartedAt(now);
        task.setFinishedAt(null);
        task.setUpdatedAt(now);
        skillExtractionRepository.updateTask(task);
    }

    private void markSuccess(SkillExtractionTaskEntity task) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(SkillExtractionTaskStatus.SUCCESS.name());
        task.setErrorMessage(null);
        if (task.getStartedAt() == null) {
            task.setStartedAt(now);
        }
        task.setFinishedAt(now);
        task.setUpdatedAt(now);
        skillExtractionRepository.updateTask(task);
    }

    private void markFailed(SkillExtractionTaskEntity task, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(SkillExtractionTaskStatus.FAILED.name());
        task.setErrorMessage(truncate(StringUtils.hasText(errorMessage) ? errorMessage : ErrorCode.LLM_CALL_FAILED.defaultMessage(),
                MAX_ERROR_MESSAGE_LENGTH));
        task.setFinishedAt(now);
        task.setUpdatedAt(now);
        skillExtractionRepository.updateTask(task);
    }

    private void writeSkills(Long snapshotId, SkillExtractionResult result) {
        skillExtractionRepository.deleteSkillsBySnapshotId(snapshotId);
        Map<String, SkillCatalogEntity> catalogByNormalizedName = skillExtractionRepository.listEnabledSkills()
                .stream()
                .collect(Collectors.toMap(
                        SkillCatalogEntity::getNormalizedName,
                        Function.identity(),
                        (left, right) -> left));

        LocalDateTime now = LocalDateTime.now();
        for (SanitizedExtractedSkill sanitizedSkill : SkillExtractionResultSanitizer.sanitize(result)) {
            SkillCatalogEntity catalog = catalogByNormalizedName.get(sanitizedSkill.getNormalizedName());
            JobSkillEntity entity = new JobSkillEntity();
            entity.setSnapshotId(snapshotId);
            entity.setSkillId(catalog == null ? null : catalog.getId());
            entity.setSkillName(catalog == null ? sanitizedSkill.getSkillName() : catalog.getName());
            entity.setNormalizedName(sanitizedSkill.getNormalizedName());
            entity.setCategory(catalog == null ? sanitizedSkill.getCategory().name() : catalog.getCategory());
            entity.setConfidence(sanitizedSkill.getConfidence());
            entity.setEvidence(sanitizedSkill.getEvidence());
            entity.setSource(SKILL_SOURCE_AI);
            entity.setCreatedAt(now);
            skillExtractionRepository.insertSkill(entity);
        }
    }

    private void copySkills(Long sourceSnapshotId, Long targetSnapshotId) {
        skillExtractionRepository.deleteSkillsBySnapshotId(targetSnapshotId);
        LocalDateTime now = LocalDateTime.now();
        for (JobSkillEntity sourceSkill : skillExtractionRepository.listSkillsBySnapshotId(sourceSnapshotId)) {
            JobSkillEntity entity = new JobSkillEntity();
            entity.setSnapshotId(targetSnapshotId);
            entity.setSkillId(sourceSkill.getSkillId());
            entity.setSkillName(sourceSkill.getSkillName());
            entity.setNormalizedName(sourceSkill.getNormalizedName());
            entity.setCategory(sourceSkill.getCategory());
            entity.setConfidence(sourceSkill.getConfidence());
            entity.setEvidence(sourceSkill.getEvidence());
            entity.setSource(SKILL_SOURCE_CACHE);
            entity.setCreatedAt(now);
            skillExtractionRepository.insertSkill(entity);
        }
    }

    private JobPostingSnapshotEntity requireSnapshot(Long snapshotId) {
        JobPostingSnapshotEntity snapshot = skillExtractionRepository.getSnapshot(snapshotId);
        if (snapshot == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位快照不存在");
        }
        return snapshot;
    }

    private JobPostingEntity requireJob(Long jobId) {
        JobPostingEntity job = skillExtractionRepository.getJob(jobId);
        if (job == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        return job;
    }

    private JobDirectionEntity requireDirection(Long directionId) {
        JobDirectionEntity direction = directionRepository.getById(directionId);
        if (direction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位方向不存在");
        }
        return direction;
    }

    private LlmSkillExtractionInput buildInput(JobPostingSnapshotEntity snapshot,
                                               JobPostingEntity job,
                                               JobDirectionEntity direction) {
        return LlmSkillExtractionInput.builder()
                .snapshotId(snapshot.getId())
                .title(snapshot.getRawTitle())
                .companyName(job.getCompanyName())
                .city(job.getCity())
                .salaryText(job.getSalaryText())
                .rawDescription(snapshot.getRawDescription())
                .directionName(direction.getName())
                .build();
    }

    private String hashInput(LlmSkillExtractionInput input) {
        String raw = String.join("\n",
                nullToEmpty(input.getTitle()),
                nullToEmpty(input.getCompanyName()),
                nullToEmpty(input.getCity()),
                nullToEmpty(input.getSalaryText()),
                nullToEmpty(input.getDirectionName()),
                nullToEmpty(input.getRawDescription()));
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(messageDigest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "计算技能提取输入哈希失败");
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
