package com.example.boss.service.impl;

import com.example.boss.dto.LearningPlanItemResponse;
import com.example.boss.dto.LearningPlanQueryRequest;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.enums.LearningItemStatus;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.LearningRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for learning plan response contract boundaries.
 */
class LearningPlanServiceImplTests {

    private final LearningRepository learningRepository = mock(LearningRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final LearningPlanServiceImpl service = new LearningPlanServiceImpl(learningRepository, directionRepository);

    /**
     * Verifies stored plan rows are filtered and sanitized before API response mapping.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        JobDirectionEntity direction = direction();
        direction.setName(null);
        LearningPlanItemEntity valid = planItem();
        valid.setSkillName(" Spring Boot ");
        valid.setNormalizedName(" spring_boot ");
        valid.setCurrentLevel(null);
        valid.setTargetLevel(8);
        valid.setLearningGoal(null);
        valid.setPracticeTask(" practice ");
        valid.setAcceptanceCriteria(null);
        valid.setStatus(" DONE ");
        LearningPlanItemEntity invalid = planItem();
        invalid.setId(2L);
        invalid.setStatus("unknown");
        when(directionRepository.getById(1L)).thenReturn(direction);
        when(learningRepository.listPlanItems(1L)).thenReturn(List.of(valid, invalid));

        List<LearningPlanItemResponse> responses = service.list(LearningPlanQueryRequest.builder()
                .directionId(1L)
                .build());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getDirectionName()).isEmpty();
            assertThat(response.getWeekNo()).isEqualTo(1);
            assertThat(response.getSkillName()).isEqualTo("Spring Boot");
            assertThat(response.getNormalizedName()).isEqualTo("spring_boot");
            assertThat(response.getCurrentLevel()).isZero();
            assertThat(response.getTargetLevel()).isEqualTo(5);
            assertThat(response.getLearningGoal()).isEmpty();
            assertThat(response.getPracticeTask()).isEqualTo("practice");
            assertThat(response.getAcceptanceCriteria()).isEmpty();
            assertThat(response.getStatus()).isEqualTo(LearningItemStatus.DONE);
        });
    }

    private LearningPlanItemEntity planItem() {
        LearningPlanItemEntity entity = new LearningPlanItemEntity();
        entity.setId(1L);
        entity.setRecommendationId(10L);
        entity.setDirectionId(1L);
        entity.setWeekNo(1);
        entity.setSkillName("Spring Boot");
        entity.setNormalizedName("spring_boot");
        entity.setCurrentLevel(1);
        entity.setTargetLevel(4);
        entity.setLearningGoal("goal");
        entity.setPracticeTask("practice");
        entity.setAcceptanceCriteria("criteria");
        entity.setStatus(LearningItemStatus.NOT_STARTED.name());
        entity.setPlannedStartDate(LocalDate.of(2026, 7, 13));
        entity.setPlannedEndDate(LocalDate.of(2026, 7, 19));
        return entity;
    }

    private JobDirectionEntity direction() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(1L);
        entity.setName("Java Backend");
        return entity;
    }
}
