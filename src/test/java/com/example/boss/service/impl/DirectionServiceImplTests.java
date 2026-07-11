package com.example.boss.service.impl;

import com.example.boss.dto.DirectionResponse;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.repository.DirectionRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for direction response contract boundaries.
 */
class DirectionServiceImplTests {

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final DirectionServiceImpl service = new DirectionServiceImpl(directionRepository);

    /**
     * Verifies direction list responses skip identity-less rows and sanitize required fields.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        JobDirectionEntity valid = direction();
        valid.setCode(" java_backend ");
        valid.setName(null);
        valid.setDescription(" backend ");
        valid.setEnabled(null);
        valid.setSortOrder(null);
        JobDirectionEntity invalid = direction();
        invalid.setId(null);
        when(directionRepository.listAll()).thenReturn(List.of(valid, invalid));

        List<DirectionResponse> responses = service.list();

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getCode()).isEqualTo("java_backend");
            assertThat(response.getName()).isEmpty();
            assertThat(response.getDescription()).isEqualTo("backend");
            assertThat(response.getEnabled()).isFalse();
            assertThat(response.getSortOrder()).isZero();
        });
    }

    private JobDirectionEntity direction() {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(1L);
        entity.setCode("java_backend");
        entity.setName("Java Backend");
        entity.setDescription("");
        entity.setEnabled(Boolean.TRUE);
        entity.setSortOrder(10);
        return entity;
    }
}
