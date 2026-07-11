package com.example.boss.service.impl;

import com.example.boss.client.LlmClient;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.SkillExtractionTaskEntity;
import com.example.boss.enums.SkillExtractionTaskStatus;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.SkillExtractionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for skill extraction task lifecycle behavior.
 */
class SkillExtractionServiceImplTests {

    private final LlmClient llmClient = mock(LlmClient.class);

    private final SkillExtractionRepository skillExtractionRepository = mock(SkillExtractionRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final SkillExtractionServiceImpl service = new SkillExtractionServiceImpl(
            llmClient,
            skillExtractionRepository,
            directionRepository);

    /**
     * Verifies a failed task can be queued again after LLM configuration or response issues are fixed.
     */
    @Test
    void queueSnapshotResetsFailedTaskToPending() {
        SkillExtractionTaskEntity failedTask = extractionTask(SkillExtractionTaskStatus.FAILED);
        failedTask.setErrorMessage("LLM_BASE_URL 或 LLM_API_KEY 未配置");
        failedTask.setStartedAt(LocalDateTime.of(2026, 7, 8, 9, 0));
        failedTask.setFinishedAt(LocalDateTime.of(2026, 7, 8, 9, 1));
        configureSnapshotInput();
        when(skillExtractionRepository.getTask(101L, "test-model", "v1")).thenReturn(failedTask);

        SkillExtractionTaskEntity queuedTask = service.queueSnapshot(101L);

        assertThat(queuedTask.getStatus()).isEqualTo(SkillExtractionTaskStatus.PENDING.name());
        assertThat(queuedTask.getErrorMessage()).isNull();
        assertThat(queuedTask.getStartedAt()).isNull();
        assertThat(queuedTask.getFinishedAt()).isNull();
        assertThat(queuedTask.getInputHash()).hasSize(64);
        verify(skillExtractionRepository).updateTask(failedTask);
    }

    /**
     * Verifies a successful task is not downgraded when the same snapshot is queued again.
     */
    @Test
    void queueSnapshotKeepsSuccessfulTaskUntouched() {
        SkillExtractionTaskEntity successfulTask = extractionTask(SkillExtractionTaskStatus.SUCCESS);
        successfulTask.setInputHash("existing-hash");
        configureSnapshotInput();
        when(skillExtractionRepository.getTask(101L, "test-model", "v1")).thenReturn(successfulTask);

        SkillExtractionTaskEntity queuedTask = service.queueSnapshot(101L);

        assertThat(queuedTask.getStatus()).isEqualTo(SkillExtractionTaskStatus.SUCCESS.name());
        assertThat(queuedTask.getInputHash()).isEqualTo("existing-hash");
        verify(skillExtractionRepository, never()).updateTask(any(SkillExtractionTaskEntity.class));
    }

    /**
     * Verifies pending candidate lookup uses the current model and prompt version.
     */
    @Test
    void listPendingSnapshotIdsUsesCurrentModelAndPromptVersion() {
        when(llmClient.model()).thenReturn("test-model");
        when(skillExtractionRepository.listExtractionCandidateSnapshotIds("test-model", "v1", 3))
                .thenReturn(List.of(101L, 102L));

        List<Long> snapshotIds = service.listPendingSnapshotIds(3);

        assertThat(snapshotIds).containsExactly(101L, 102L);
    }

    private void configureSnapshotInput() {
        when(llmClient.provider()).thenReturn("test-provider");
        when(llmClient.model()).thenReturn("test-model");
        when(skillExtractionRepository.getSnapshot(101L)).thenReturn(snapshot());
        when(skillExtractionRepository.getJob(201L)).thenReturn(job());
        when(directionRepository.getById(eq(301L))).thenReturn(direction());
    }

    private SkillExtractionTaskEntity extractionTask(SkillExtractionTaskStatus status) {
        SkillExtractionTaskEntity entity = new SkillExtractionTaskEntity();
        entity.setId(11L);
        entity.setSnapshotId(101L);
        entity.setProvider("test-provider");
        entity.setModel("test-model");
        entity.setPromptVersion("v1");
        entity.setInputHash("old-hash");
        entity.setStatus(status.name());
        entity.setCreatedAt(LocalDateTime.of(2026, 7, 8, 8, 0));
        entity.setUpdatedAt(LocalDateTime.of(2026, 7, 8, 8, 1));
        return entity;
    }

    private JobPostingSnapshotEntity snapshot() {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setId(101L);
        entity.setJobId(201L);
        entity.setDirectionId(301L);
        entity.setSnapshotDate(LocalDate.of(2026, 7, 8));
        entity.setRawTitle("Java Backend Engineer");
        entity.setRawDescription("Spring Boot and MySQL required");
        return entity;
    }

    private JobPostingEntity job() {
        JobPostingEntity entity = new JobPostingEntity();
        entity.setId(201L);
        entity.setCompanyName("Example Company");
        entity.setCity("Hangzhou");
        entity.setSalaryText("25-35K");
        return entity;
    }

    private JobDirectionEntity direction() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(301L);
        entity.setName("Java后端");
        return entity;
    }
}
