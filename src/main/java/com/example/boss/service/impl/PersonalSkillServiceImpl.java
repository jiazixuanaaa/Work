package com.example.boss.service.impl;

import com.example.boss.dto.PersonalSkillQueryRequest;
import com.example.boss.dto.PersonalSkillRequest;
import com.example.boss.dto.PersonalSkillResponse;
import com.example.boss.domain.LearningResponseSanitizer;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.entity.SkillCatalogEntity;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.SkillCategory;
import com.example.boss.handler.BusinessException;
import com.example.boss.repository.PersonalSkillRepository;
import com.example.boss.service.PersonalSkillService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Default personal skill service.
 */
@Service
public class PersonalSkillServiceImpl implements PersonalSkillService {

    private final PersonalSkillRepository personalSkillRepository;

    /**
     * Creates the personal skill service.
     *
     * @param personalSkillRepository personal skill repository
     */
    public PersonalSkillServiceImpl(PersonalSkillRepository personalSkillRepository) {
        this.personalSkillRepository = personalSkillRepository;
    }

    @Override
    public List<PersonalSkillResponse> list(PersonalSkillQueryRequest request) {
        return personalSkillRepository.list(request.getCategory(), request.getKeyword()).stream()
                .filter(LearningResponseSanitizer::hasRequiredPersonalSkillFields)
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PersonalSkillResponse create(PersonalSkillRequest request) {
        String normalizedName = normalize(request.getSkillName());
        assertNoDuplicate(normalizedName, null);
        LocalDateTime now = LocalDateTime.now();
        PersonalSkillProfileEntity entity = buildEntity(null, request, normalizedName, now, now);
        entity.setSkillId(resolveSkillId(normalizedName, request.getCategory()));
        personalSkillRepository.insert(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PersonalSkillResponse update(Long id, PersonalSkillRequest request) {
        PersonalSkillProfileEntity existing = requirePersonalSkill(id);
        String normalizedName = normalize(request.getSkillName());
        assertNoDuplicate(normalizedName, id);
        PersonalSkillProfileEntity entity = buildEntity(id, request, normalizedName, existing.getCreatedAt(), LocalDateTime.now());
        entity.setSkillId(resolveSkillId(normalizedName, request.getCategory()));
        personalSkillRepository.updateById(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean delete(Long id) {
        requirePersonalSkill(id);
        personalSkillRepository.deleteById(id);
        return true;
    }

    private PersonalSkillProfileEntity buildEntity(Long id,
                                                   PersonalSkillRequest request,
                                                   String normalizedName,
                                                   LocalDateTime createdAt,
                                                   LocalDateTime updatedAt) {
        PersonalSkillProfileEntity entity = new PersonalSkillProfileEntity();
        entity.setId(id);
        entity.setSkillName(request.getSkillName().trim());
        entity.setNormalizedName(normalizedName);
        entity.setCategory(request.getCategory().name());
        entity.setCurrentLevel(request.getCurrentLevel());
        entity.setTargetLevel(request.getTargetLevel());
        entity.setPriorityEnabled(request.getPriorityEnabled());
        entity.setNote(StringUtils.hasText(request.getNote()) ? request.getNote().trim() : "");
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
        return entity;
    }

    private void assertNoDuplicate(String normalizedName, Long currentId) {
        PersonalSkillProfileEntity duplicate = personalSkillRepository.getByNormalizedName(normalizedName);
        if (duplicate != null && !duplicate.getId().equals(currentId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "个人技能已存在");
        }
    }

    private PersonalSkillProfileEntity requirePersonalSkill(Long id) {
        PersonalSkillProfileEntity entity = personalSkillRepository.getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "个人技能不存在");
        }
        return entity;
    }

    private PersonalSkillResponse toResponse(PersonalSkillProfileEntity entity) {
        return PersonalSkillResponse.builder()
                .id(entity.getId())
                .skillId(entity.getSkillId())
                .skillName(LearningResponseSanitizer.textOrEmpty(entity.getSkillName()))
                .normalizedName(LearningResponseSanitizer.textOrEmpty(entity.getNormalizedName()))
                .category(LearningResponseSanitizer.parseSkillCategory(entity.getCategory()))
                .currentLevel(LearningResponseSanitizer.boundedLevel(entity.getCurrentLevel()))
                .targetLevel(LearningResponseSanitizer.boundedLevel(entity.getTargetLevel()))
                .priorityEnabled(LearningResponseSanitizer.falseWhenNull(entity.getPriorityEnabled()))
                .note(LearningResponseSanitizer.textOrEmpty(entity.getNote()))
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * Resolves a personal skill to the standard catalog when normalized name and category both match.
     *
     * @param normalizedName normalized skill name
     * @param category skill category
     * @return catalog skill id, or null when no enabled catalog match exists
     */
    private Long resolveSkillId(String normalizedName, SkillCategory category) {
        SkillCatalogEntity catalog = personalSkillRepository.getEnabledCatalogSkill(normalizedName, category);
        return catalog == null ? null : catalog.getId();
    }

    private String normalize(String value) {
        return value.trim().toLowerCase().replaceAll("[\\s-]+", "_");
    }
}
