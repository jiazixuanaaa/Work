package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.entity.SkillCatalogEntity;
import com.example.boss.enums.SkillCategory;
import com.example.boss.mapper.PersonalSkillProfileMapper;
import com.example.boss.mapper.SkillCatalogMapper;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * Data access facade for personal skill profiles.
 */
@Repository
public class PersonalSkillRepository {

    private final PersonalSkillProfileMapper personalSkillProfileMapper;

    private final SkillCatalogMapper skillCatalogMapper;

    /**
     * Creates the personal skill repository.
     *
     * @param personalSkillProfileMapper personal skill mapper
     * @param skillCatalogMapper skill catalog mapper
     */
    public PersonalSkillRepository(PersonalSkillProfileMapper personalSkillProfileMapper,
                                   SkillCatalogMapper skillCatalogMapper) {
        this.personalSkillProfileMapper = personalSkillProfileMapper;
        this.skillCatalogMapper = skillCatalogMapper;
    }

    /**
     * Lists personal skills by optional filters.
     *
     * @param category optional skill category
     * @param keyword optional skill keyword
     * @return matching personal skill profiles
     */
    public List<PersonalSkillProfileEntity> list(SkillCategory category, String keyword) {
        LambdaQueryWrapper<PersonalSkillProfileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(category != null, PersonalSkillProfileEntity::getCategory, category == null ? null : category.name())
                .and(StringUtils.hasText(keyword), nested -> nested
                        .like(PersonalSkillProfileEntity::getSkillName, keyword.trim())
                        .or()
                        .like(PersonalSkillProfileEntity::getNormalizedName, normalize(keyword)))
                .orderByDesc(PersonalSkillProfileEntity::getPriorityEnabled)
                .orderByAsc(PersonalSkillProfileEntity::getCategory)
                .orderByAsc(PersonalSkillProfileEntity::getSkillName)
                .orderByAsc(PersonalSkillProfileEntity::getId);
        return personalSkillProfileMapper.selectList(wrapper);
    }

    /**
     * Lists personal skills that are enabled for recommendation scoring.
     *
     * @return priority-enabled personal skill profiles
     */
    public List<PersonalSkillProfileEntity> listPriorityEnabled() {
        return personalSkillProfileMapper.selectList(new LambdaQueryWrapper<PersonalSkillProfileEntity>()
                .eq(PersonalSkillProfileEntity::getPriorityEnabled, Boolean.TRUE)
                .orderByAsc(PersonalSkillProfileEntity::getNormalizedName)
                .orderByAsc(PersonalSkillProfileEntity::getId));
    }

    /**
     * Gets one personal skill by id.
     *
     * @param id personal skill id
     * @return personal skill profile, or null when absent
     */
    public PersonalSkillProfileEntity getById(Long id) {
        return personalSkillProfileMapper.selectById(id);
    }

    /**
     * Finds one personal skill by normalized name.
     *
     * @param normalizedName normalized skill name
     * @return personal skill profile, or null when absent
     */
    public PersonalSkillProfileEntity getByNormalizedName(String normalizedName) {
        return personalSkillProfileMapper.selectOne(new LambdaQueryWrapper<PersonalSkillProfileEntity>()
                .eq(PersonalSkillProfileEntity::getNormalizedName, normalizedName));
    }

    /**
     * Finds one enabled catalog skill by normalized name and category.
     *
     * @param normalizedName normalized skill name
     * @param category skill category
     * @return enabled catalog skill, or null when absent
     */
    public SkillCatalogEntity getEnabledCatalogSkill(String normalizedName, SkillCategory category) {
        return skillCatalogMapper.selectOne(new LambdaQueryWrapper<SkillCatalogEntity>()
                .eq(SkillCatalogEntity::getNormalizedName, normalizedName)
                .eq(SkillCatalogEntity::getCategory, category.name())
                .eq(SkillCatalogEntity::getEnabled, Boolean.TRUE));
    }

    /**
     * Inserts a personal skill profile.
     *
     * @param entity personal skill profile
     */
    public void insert(PersonalSkillProfileEntity entity) {
        personalSkillProfileMapper.insert(entity);
    }

    /**
     * Updates a personal skill profile by id.
     *
     * @param entity personal skill profile
     */
    public void updateById(PersonalSkillProfileEntity entity) {
        personalSkillProfileMapper.updateById(entity);
    }

    /**
     * Deletes a personal skill profile by id.
     *
     * @param id personal skill id
     */
    public void deleteById(Long id) {
        personalSkillProfileMapper.deleteById(id);
    }

    private String normalize(String value) {
        return value.trim().toLowerCase().replaceAll("[\\s-]+", "_");
    }
}
