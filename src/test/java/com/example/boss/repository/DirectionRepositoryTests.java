package com.example.boss.repository;

import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.mapper.JobDirectionMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for direction repository boundary behavior.
 */
class DirectionRepositoryTests {

    private final JobDirectionMapper mapper = mock(JobDirectionMapper.class);

    private final DirectionRepository repository = new DirectionRepository(mapper);

    /**
     * Verifies id maps skip dirty rows missing the primary key.
     */
    @Test
    void mapByIdSkipsRowsMissingId() {
        JobDirectionEntity missingId = direction(null, "dirty");
        JobDirectionEntity valid = direction(2L, "java_backend");
        when(mapper.selectList(any())).thenReturn(List.of(missingId, valid));

        Map<Long, JobDirectionEntity> result = repository.mapById();

        assertThat(result).containsOnlyKeys(2L);
        assertThat(result.get(2L).getCode()).isEqualTo("java_backend");
    }

    private JobDirectionEntity direction(Long id, String code) {
        JobDirectionEntity entity = new JobDirectionEntity();
        entity.setId(id);
        entity.setCode(code);
        return entity;
    }
}
