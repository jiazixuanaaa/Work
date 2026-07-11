package com.example.boss.service.impl;

import com.example.boss.dto.SearchConditionQueryRequest;
import com.example.boss.dto.SearchConditionRequest;
import com.example.boss.dto.SearchConditionResponse;
import com.example.boss.domain.ReferenceDataResponseSanitizer;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.enums.CityScope;
import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.SearchConditionRepository;
import com.example.boss.service.SearchConditionService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Default implementation for search condition management.
 */
@Service
public class SearchConditionServiceImpl implements SearchConditionService {

    private final SearchConditionRepository searchConditionRepository;

    private final DirectionRepository directionRepository;

    /**
     * Creates the search condition service.
     *
     * @param searchConditionRepository search condition repository
     * @param directionRepository direction repository
     */
    public SearchConditionServiceImpl(SearchConditionRepository searchConditionRepository,
                                      DirectionRepository directionRepository) {
        this.searchConditionRepository = searchConditionRepository;
        this.directionRepository = directionRepository;
    }

    @Override
    public List<SearchConditionResponse> list(SearchConditionQueryRequest request) {
        Map<Long, JobDirectionEntity> directionMap = directionRepository.mapById();
        return searchConditionRepository.list(request.getDirectionId(), request.getEnabled()).stream()
                .filter(ReferenceDataResponseSanitizer::hasRequiredSearchConditionFields)
                .map(entity -> toResponse(entity, directionMap.get(entity.getDirectionId())))
                .toList();
    }

    @Override
    public SearchConditionResponse create(SearchConditionRequest request) {
        JobDirectionEntity direction = requireDirection(request.getDirectionId());
        SearchConditionEntity entity = buildEntity(null, request, LocalDateTime.now());
        assertNoDuplicate(entity);
        searchConditionRepository.insert(entity);
        return toResponse(entity, direction);
    }

    @Override
    public SearchConditionResponse update(Long id, SearchConditionRequest request) {
        SearchConditionEntity existing = searchConditionRepository.getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "搜索条件不存在");
        }
        JobDirectionEntity direction = requireDirection(request.getDirectionId());
        SearchConditionEntity entity = buildEntity(id, request, existing.getCreatedAt());
        assertNoDuplicate(entity);
        searchConditionRepository.updateById(entity);
        entity.setUpdatedAt(LocalDateTime.now());
        return toResponse(entity, direction);
    }

    private SearchConditionEntity buildEntity(Long id, SearchConditionRequest request, LocalDateTime createdAt) {
        validateCity(request);
        LocalDateTime now = LocalDateTime.now();
        SearchConditionEntity entity = new SearchConditionEntity();
        entity.setId(id);
        entity.setDirectionId(request.getDirectionId());
        entity.setKeyword(request.getKeyword().trim());
        entity.setCityScope(request.getCityScope().name());
        entity.setCityName(normalizeOptional(request.getCityName()));
        entity.setExperience(normalizeOptional(request.getExperience()));
        entity.setSalaryRange(normalizeOptional(request.getSalaryRange()));
        entity.setEnabled(request.getEnabled());
        entity.setCreatedAt(createdAt == null ? now : createdAt);
        entity.setUpdatedAt(now);
        return entity;
    }

    private void validateCity(SearchConditionRequest request) {
        if (request.getCityScope() == CityScope.CITY && !StringUtils.hasText(request.getCityName())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "cityScope 为 CITY 时 cityName 必填");
        }
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private JobDirectionEntity requireDirection(Long directionId) {
        JobDirectionEntity direction = directionRepository.getById(directionId);
        if (direction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位方向不存在");
        }
        return direction;
    }

    private void assertNoDuplicate(SearchConditionEntity entity) {
        SearchConditionEntity duplicate = searchConditionRepository.findDuplicate(entity);
        if (duplicate != null) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "搜索条件已存在");
        }
    }

    private SearchConditionResponse toResponse(SearchConditionEntity entity, JobDirectionEntity direction) {
        return SearchConditionResponse.builder()
                .id(entity.getId())
                .directionId(entity.getDirectionId())
                .directionName(direction == null ? "" : ReferenceDataResponseSanitizer.textOrEmpty(direction.getName()))
                .keyword(ReferenceDataResponseSanitizer.textOrEmpty(entity.getKeyword()))
                .cityScope(ReferenceDataResponseSanitizer.parseCityScope(entity.getCityScope()).name())
                .cityName(ReferenceDataResponseSanitizer.textOrEmpty(entity.getCityName()))
                .experience(ReferenceDataResponseSanitizer.textOrEmpty(entity.getExperience()))
                .salaryRange(ReferenceDataResponseSanitizer.textOrEmpty(entity.getSalaryRange()))
                .enabled(ReferenceDataResponseSanitizer.falseWhenNull(entity.getEnabled()))
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
