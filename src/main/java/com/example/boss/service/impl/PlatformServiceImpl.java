package com.example.boss.service.impl;

import com.example.boss.dto.PlatformResponse;
import com.example.boss.domain.ReferenceDataResponseSanitizer;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.service.PlatformService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default implementation for platform queries.
 */
@Service
public class PlatformServiceImpl implements PlatformService {

    private final PlatformRepository platformRepository;

    /**
     * Creates the platform service.
     *
     * @param platformRepository platform repository
     */
    public PlatformServiceImpl(PlatformRepository platformRepository) {
        this.platformRepository = platformRepository;
    }

    @Override
    public List<PlatformResponse> list() {
        return platformRepository.listAll().stream()
                .filter(ReferenceDataResponseSanitizer::hasRequiredPlatformFields)
                .map(this::toResponse)
                .toList();
    }

    private PlatformResponse toResponse(JobPlatformEntity entity) {
        return PlatformResponse.builder()
                .id(entity.getId())
                .code(ReferenceDataResponseSanitizer.textOrEmpty(entity.getCode()))
                .name(ReferenceDataResponseSanitizer.textOrEmpty(entity.getName()))
                .baseUrl(ReferenceDataResponseSanitizer.textOrEmpty(entity.getBaseUrl()))
                .enabled(ReferenceDataResponseSanitizer.falseWhenNull(entity.getEnabled()))
                .sortOrder(ReferenceDataResponseSanitizer.zeroWhenNull(entity.getSortOrder()))
                .build();
    }
}
