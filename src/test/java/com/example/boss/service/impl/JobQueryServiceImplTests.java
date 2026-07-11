package com.example.boss.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.dto.JobDetailResponse;
import com.example.boss.dto.JobQueryRequest;
import com.example.boss.dto.JobSummaryResponse;
import com.example.boss.dto.PageResponse;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.JobPostingEntity;
import com.example.boss.entity.JobPostingSnapshotEntity;
import com.example.boss.entity.JobSkillEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.JobPostingRepository;
import com.example.boss.repository.PlatformRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for job query response contract boundaries.
 */
class JobQueryServiceImplTests {

    private final JobPostingRepository jobPostingRepository = mock(JobPostingRepository.class);

    private final PlatformRepository platformRepository = mock(PlatformRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final JobQueryServiceImpl service = new JobQueryServiceImpl(
            jobPostingRepository,
            platformRepository,
            directionRepository);

    /**
     * Verifies list responses keep OpenAPI-required job summary fields non-null.
     */
    @Test
    void pageSanitizesStoredRequiredSummaryFields() {
        JobQueryRequest request = JobQueryRequest.builder().build();
        JobPostingEntity job = job();
        job.setPlatformId(null);
        job.setTitle(null);
        job.setCompanyName(null);
        job.setCity(null);
        job.setSalaryText(null);
        job.setExperienceRequirement(null);
        job.setEducationRequirement(null);
        job.setDetailUrl(null);
        job.setLastSeenAt(null);
        job.setUpdatedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        JobPostingSnapshotEntity snapshot = snapshot();
        snapshot.setDirectionId(null);
        Page<JobPostingEntity> page = Page.of(1, 20, 1);
        page.setRecords(List.of(job));
        when(jobPostingRepository.pageJobs(1, 20, request, null)).thenReturn(page);
        when(jobPostingRepository.listSnapshotsByJobIds(List.of(1L))).thenReturn(List.of(snapshot));
        when(platformRepository.mapById()).thenReturn(Map.of());
        when(directionRepository.mapById()).thenReturn(Map.of());

        PageResponse<JobSummaryResponse> response = service.page(request);

        assertThat(response.getRecords()).singleElement().satisfies(summary -> {
            assertThat(summary.getTitle()).isEmpty();
            assertThat(summary.getCompanyName()).isEmpty();
            assertThat(summary.getPlatformId()).isZero();
            assertThat(summary.getPlatformName()).isEmpty();
            assertThat(summary.getDirectionId()).isZero();
            assertThat(summary.getDirectionName()).isEmpty();
            assertThat(summary.getCity()).isEmpty();
            assertThat(summary.getSalaryText()).isEmpty();
            assertThat(summary.getExperienceRequirement()).isEmpty();
            assertThat(summary.getEducationRequirement()).isEmpty();
            assertThat(summary.getDetailUrl()).isEmpty();
            assertThat(summary.getLastSeenAt()).isEqualTo(job.getUpdatedAt());
        });
    }

    /**
     * Verifies detail responses skip invalid snapshots and invalid extracted skill rows.
     */
    @Test
    void detailSkipsInvalidSnapshotsAndSkillsThenSanitizesResponseFields() {
        JobPostingEntity job = job();
        job.setTitle(null);
        JobPostingSnapshotEntity invalidSnapshot = snapshot();
        invalidSnapshot.setId(2L);
        invalidSnapshot.setSnapshotDate(null);
        JobPostingSnapshotEntity validSnapshot = snapshot();
        validSnapshot.setId(3L);
        validSnapshot.setRawTitle(null);
        validSnapshot.setRawDescription(null);
        JobSkillEntity invalidSkill = skill("Bad", "bad", "unknown", BigDecimal.valueOf(0.8));
        JobSkillEntity missingNameSkill = skill(null, "missing", SkillCategory.backend.name(), BigDecimal.valueOf(0.8));
        JobSkillEntity validSkill = skill("Spring Boot", null, SkillCategory.backend.name(), BigDecimal.valueOf(1.5));
        validSkill.setEvidence(null);
        validSkill.setSource(null);
        JobPlatformEntity platform = platform();
        platform.setName(null);
        JobDirectionEntity direction = direction();
        direction.setName(null);
        when(jobPostingRepository.getJobById(1L)).thenReturn(job);
        when(jobPostingRepository.listSnapshotsByJobId(1L)).thenReturn(List.of(invalidSnapshot, validSnapshot));
        when(jobPostingRepository.listSkillsBySnapshotId(3L)).thenReturn(List.of(invalidSkill, missingNameSkill, validSkill));
        when(platformRepository.mapById()).thenReturn(Map.of(1L, platform));
        when(directionRepository.mapById()).thenReturn(Map.of(2L, direction));

        JobDetailResponse response = service.detail(1L);

        assertThat(response.getTitle()).isEmpty();
        assertThat(response.getPlatformName()).isEmpty();
        assertThat(response.getDirectionName()).isEmpty();
        assertThat(response.getLatestSnapshot().getId()).isEqualTo(3L);
        assertThat(response.getLatestSnapshot().getRawTitle()).isEmpty();
        assertThat(response.getLatestSnapshot().getRawDescription()).isEmpty();
        assertThat(response.getSnapshots()).singleElement().satisfies(snapshot -> assertThat(snapshot.getId()).isEqualTo(3L));
        assertThat(response.getSkills()).singleElement().satisfies(skill -> {
            assertThat(skill.getSkillName()).isEqualTo("Spring Boot");
            assertThat(skill.getNormalizedName()).isEmpty();
            assertThat(skill.getCategory()).isEqualTo(SkillCategory.backend);
            assertThat(skill.getConfidence()).isEqualByComparingTo("1.0000");
            assertThat(skill.getEvidence()).isEmpty();
            assertThat(skill.getSource()).isEmpty();
        });
    }

    private JobPostingEntity job() {
        JobPostingEntity entity = new JobPostingEntity();
        entity.setId(1L);
        entity.setPlatformId(1L);
        entity.setTitle("Java Backend");
        entity.setCompanyName("Example");
        entity.setCity("Shanghai");
        entity.setSalaryText("20-30K");
        entity.setExperienceRequirement("3 years");
        entity.setEducationRequirement("Bachelor");
        entity.setDetailUrl("https://example.com/job/1");
        entity.setLastSeenAt(LocalDateTime.of(2026, 7, 9, 9, 0));
        return entity;
    }

    private JobPostingSnapshotEntity snapshot() {
        JobPostingSnapshotEntity entity = new JobPostingSnapshotEntity();
        entity.setId(1L);
        entity.setJobId(1L);
        entity.setDirectionId(2L);
        entity.setSnapshotDate(LocalDate.of(2026, 7, 9));
        entity.setRawTitle("Java Backend");
        entity.setRawDescription("Spring Boot");
        entity.setCreatedAt(LocalDateTime.of(2026, 7, 9, 9, 30));
        return entity;
    }

    private JobSkillEntity skill(String skillName, String normalizedName, String category, BigDecimal confidence) {
        JobSkillEntity entity = new JobSkillEntity();
        entity.setId(1L);
        entity.setSkillName(skillName);
        entity.setNormalizedName(normalizedName);
        entity.setCategory(category);
        entity.setConfidence(confidence);
        entity.setEvidence("evidence");
        entity.setSource("AI");
        return entity;
    }

    private JobPlatformEntity platform() {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(1L);
        entity.setName("BOSS直聘");
        return entity;
    }

    private JobDirectionEntity direction() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(2L);
        entity.setName("Java后端");
        return entity;
    }
}
