package com.example.boss.service.impl;

import com.example.boss.dto.DirectionResponse;
import com.example.boss.domain.ReferenceDataResponseSanitizer;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.service.DirectionService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default implementation for direction queries.
 */
@Service
public class DirectionServiceImpl implements DirectionService {

    private final DirectionRepository directionRepository;

    /**
     * Creates the direction service.
     *
     * @param directionRepository direction repository
     */
    public DirectionServiceImpl(DirectionRepository directionRepository) {
        this.directionRepository = directionRepository;
    }

    @Override
    public List<DirectionResponse> list() {
        return directionRepository.listAll().stream()
                .filter(ReferenceDataResponseSanitizer::hasRequiredDirectionFields)
                .map(this::toResponse)
                .toList();
    }

    private DirectionResponse toResponse(JobDirectionEntity entity) {
        return DirectionResponse.builder()
                .id(entity.getId())
                .code(ReferenceDataResponseSanitizer.textOrEmpty(entity.getCode()))
                .name(ReferenceDataResponseSanitizer.textOrEmpty(entity.getName()))
                .description(ReferenceDataResponseSanitizer.textOrEmpty(entity.getDescription()))
                .enabled(ReferenceDataResponseSanitizer.falseWhenNull(entity.getEnabled()))
                .sortOrder(ReferenceDataResponseSanitizer.zeroWhenNull(entity.getSortOrder()))
                .build();
    }
}
