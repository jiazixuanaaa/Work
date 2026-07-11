package com.example.boss.repository;

import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.mapper.JobPlatformMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for platform repository boundary behavior.
 */
class PlatformRepositoryTests {

    private final JobPlatformMapper mapper = mock(JobPlatformMapper.class);

    private final PlatformRepository repository = new PlatformRepository(mapper);

    /**
     * Verifies id maps skip dirty rows missing the primary key.
     */
    @Test
    void mapByIdSkipsRowsMissingId() {
        JobPlatformEntity missingId = platform(null, "dirty");
        JobPlatformEntity valid = platform(1L, "boss");
        when(mapper.selectList(any())).thenReturn(List.of(missingId, valid));

        Map<Long, JobPlatformEntity> result = repository.mapById();

        assertThat(result).containsOnlyKeys(1L);
        assertThat(result.get(1L).getCode()).isEqualTo("boss");
    }

    private JobPlatformEntity platform(Long id, String code) {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(id);
        entity.setCode(code);
        return entity;
    }
}
