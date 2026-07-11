package com.example.boss.service.impl;

import com.example.boss.dto.PlatformResponse;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.repository.PlatformRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for platform response contract boundaries.
 */
class PlatformServiceImplTests {

    private final PlatformRepository platformRepository = mock(PlatformRepository.class);

    private final PlatformServiceImpl service = new PlatformServiceImpl(platformRepository);

    /**
     * Verifies platform list responses skip identity-less rows and sanitize required fields.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        JobPlatformEntity valid = platform();
        valid.setCode(" boss ");
        valid.setName(null);
        valid.setBaseUrl(" https://example.com ");
        valid.setEnabled(null);
        valid.setSortOrder(null);
        JobPlatformEntity invalid = platform();
        invalid.setId(null);
        when(platformRepository.listAll()).thenReturn(List.of(valid, invalid));

        List<PlatformResponse> responses = service.list();

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getCode()).isEqualTo("boss");
            assertThat(response.getName()).isEmpty();
            assertThat(response.getBaseUrl()).isEqualTo("https://example.com");
            assertThat(response.getEnabled()).isFalse();
            assertThat(response.getSortOrder()).isZero();
        });
    }

    private JobPlatformEntity platform() {
        JobPlatformEntity entity = new JobPlatformEntity();
        entity.setId(1L);
        entity.setCode("boss");
        entity.setName("Boss");
        entity.setBaseUrl("https://www.zhipin.com");
        entity.setEnabled(Boolean.TRUE);
        entity.setSortOrder(10);
        return entity;
    }
}
