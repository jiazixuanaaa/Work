package com.example.boss.service.impl;

import com.example.boss.domain.CollectedJobItem;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.JobPostingRepository;
import com.example.boss.service.SkillExtractionService;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for collected job persistence behavior.
 */
class CollectedJobPersistenceServiceImplTests {

    private static final LocalDate SNAPSHOT_DATE = LocalDate.of(2026, 7, 8);

    private final JobPostingRepository jobPostingRepository = mock(JobPostingRepository.class);

    private final SkillExtractionService skillExtractionService = mock(SkillExtractionService.class);

    private final CollectedJobPersistenceServiceImpl service = new CollectedJobPersistenceServiceImpl(
            jobPostingRepository,
            skillExtractionService);

    /**
     * Verifies one malformed platform row does not stop valid rows in the same batch.
     */
    @Test
    void skipsInvalidCollectedItemsAndPersistsValidItems() {
        configureInsertIds();
        when(jobPostingRepository.getJobByPlatformJobId(eq(1L), anyString())).thenReturn(null);
        when(jobPostingRepository.getSnapshotByUnique(anyLong(), eq(SNAPSHOT_DATE), anyString())).thenReturn(null);

        int savedCount = service.saveCollectedJobs(
                1L,
                2L,
                3L,
                SNAPSHOT_DATE,
                List.of(validItem("valid-1"), invalidItem("invalid-1"), validItem("valid-2")));

        assertThat(savedCount).isEqualTo(2);
        verify(jobPostingRepository, times(2)).insertJob(any(JobPostingEntity.class));
        verify(jobPostingRepository, times(2)).insertSnapshot(any(JobPostingSnapshotEntity.class));
        verify(skillExtractionService).queueSnapshot(101L);
        verify(skillExtractionService).queueSnapshot(102L);
    }

    /**
     * Verifies duplicate snapshots are not counted and are not queued for extraction again.
     */
    @Test
    void duplicateSnapshotsAreNotQueuedAgain() {
        configureInsertIds();
        JobPostingSnapshotEntity existingSnapshot = new JobPostingSnapshotEntity();
        existingSnapshot.setId(99L);
        when(jobPostingRepository.getJobByPlatformJobId(eq(1L), anyString())).thenReturn(null);
        when(jobPostingRepository.getSnapshotByUnique(anyLong(), eq(SNAPSHOT_DATE), anyString()))
                .thenReturn(existingSnapshot);

        int savedCount = service.saveCollectedJobs(
                1L,
                2L,
                3L,
                SNAPSHOT_DATE,
                List.of(validItem("duplicate-1")));

        assertThat(savedCount).isZero();
        verify(jobPostingRepository, never()).insertSnapshot(any(JobPostingSnapshotEntity.class));
        verify(skillExtractionService, never()).queueSnapshot(anyLong());
    }

    /**
     * Verifies internal failures are not hidden as skipped platform data.
     */
    @Test
    void propagatesNonValidationBusinessExceptions() {
        when(jobPostingRepository.getJobByPlatformJobId(eq(1L), anyString()))
                .thenThrow(new BusinessException(ErrorCode.INTERNAL_ERROR, "database unavailable"));

        assertThatThrownBy(() -> service.saveCollectedJobs(
                1L,
                2L,
                3L,
                SNAPSHOT_DATE,
                List.of(validItem("valid-1"))))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ErrorCode.INTERNAL_ERROR));
    }

    /**
     * Verifies missing persistence context still fails the whole call.
     */
    @Test
    void missingPersistenceContextFailsWholeBatch() {
        assertThatThrownBy(() -> service.saveCollectedJobs(
                null,
                2L,
                3L,
                SNAPSHOT_DATE,
                List.of(validItem("valid-1"))))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ErrorCode.VALIDATION_FAILED));
    }

    /**
     * Configures repository insert methods to mimic MyBatis-Plus generated ids.
     */
    private void configureInsertIds() {
        AtomicLong nextJobId = new AtomicLong(11L);
        AtomicLong nextSnapshotId = new AtomicLong(101L);
        doAnswer(invocation -> {
            JobPostingEntity entity = invocation.getArgument(0);
            entity.setId(nextJobId.getAndIncrement());
            return null;
        }).when(jobPostingRepository).insertJob(any(JobPostingEntity.class));
        doAnswer(invocation -> {
            JobPostingSnapshotEntity entity = invocation.getArgument(0);
            entity.setId(nextSnapshotId.getAndIncrement());
            return null;
        }).when(jobPostingRepository).insertSnapshot(any(JobPostingSnapshotEntity.class));
    }

    /**
     * Creates a valid collected job item.
     *
     * @param platformJobId platform job id
     * @return collected job item
     */
    private CollectedJobItem validItem(String platformJobId) {
        return CollectedJobItem.builder()
                .platformJobId(platformJobId)
                .title("Java Backend Engineer")
                .companyName("Example Company")
                .city("Hangzhou")
                .salaryText("25-35K")
                .experienceRequirement("3-5 years")
                .educationRequirement("Bachelor")
                .detailUrl("https://example.com/jobs/" + platformJobId)
                .rawDescription("Spring Boot and MySQL required")
                .rawJson("{\"source\":\"unit-test\"}")
                .contentHash("")
                .build();
    }

    /**
     * Creates an invalid item with a missing required title.
     *
     * @param platformJobId platform job id
     * @return invalid collected job item
     */
    private CollectedJobItem invalidItem(String platformJobId) {
        return CollectedJobItem.builder()
                .platformJobId(platformJobId)
                .companyName("Broken Company")
                .detailUrl("https://example.com/jobs/" + platformJobId)
                .rawJson("{}")
                .build();
    }
}
