package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.mapper.SearchConditionMapper;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for search conditions.
 */
@Repository
public class SearchConditionRepository {

    private final SearchConditionMapper searchConditionMapper;

    /**
     * Creates the search condition repository.
     *
     * @param searchConditionMapper search condition mapper
     */
    public SearchConditionRepository(SearchConditionMapper searchConditionMapper) {
        this.searchConditionMapper = searchConditionMapper;
    }

    /**
     * Lists search conditions by optional filters.
     *
     * @param directionId optional direction id
     * @param enabled optional enabled flag
     * @return matching conditions
     */
    public List<SearchConditionEntity> list(Long directionId, Boolean enabled) {
        LambdaQueryWrapper<SearchConditionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(directionId != null, SearchConditionEntity::getDirectionId, directionId)
                .eq(enabled != null, SearchConditionEntity::getEnabled, enabled)
                .orderByAsc(SearchConditionEntity::getDirectionId)
                .orderByAsc(SearchConditionEntity::getId);
        return searchConditionMapper.selectList(wrapper);
    }

    /**
     * Gets one search condition by id.
     *
     * @param id search condition id
     * @return search condition, or null when absent
     */
    public SearchConditionEntity getById(Long id) {
        return searchConditionMapper.selectById(id);
    }

    /**
     * Finds an existing condition with the same uniqueness fields.
     *
     * @param entity candidate entity
     * @return duplicate entity, or null when absent
     */
    public SearchConditionEntity findDuplicate(SearchConditionEntity entity) {
        return searchConditionMapper.selectOne(new LambdaQueryWrapper<SearchConditionEntity>()
                .eq(SearchConditionEntity::getDirectionId, entity.getDirectionId())
                .eq(SearchConditionEntity::getKeyword, entity.getKeyword())
                .eq(SearchConditionEntity::getCityScope, entity.getCityScope())
                .eq(SearchConditionEntity::getCityName, entity.getCityName())
                .eq(SearchConditionEntity::getExperience, entity.getExperience())
                .eq(SearchConditionEntity::getSalaryRange, entity.getSalaryRange())
                .ne(entity.getId() != null, SearchConditionEntity::getId, entity.getId()));
    }

    /**
     * Inserts a new search condition.
     *
     * @param entity search condition entity
     */
    public void insert(SearchConditionEntity entity) {
        searchConditionMapper.insert(entity);
    }

    /**
     * Updates an existing search condition by id.
     *
     * @param entity search condition entity
     */
    public void updateById(SearchConditionEntity entity) {
        searchConditionMapper.updateById(entity);
    }
}
