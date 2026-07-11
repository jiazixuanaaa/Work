package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.mapper.JobDirectionMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for job directions.
 */
@Repository
public class DirectionRepository {

    private final JobDirectionMapper jobDirectionMapper;

    /**
     * Creates the direction repository.
     *
     * @param jobDirectionMapper direction mapper
     */
    public DirectionRepository(JobDirectionMapper jobDirectionMapper) {
        this.jobDirectionMapper = jobDirectionMapper;
    }

    /**
     * Lists directions ordered for frontend display.
     *
     * @return ordered direction entities
     */
    public List<JobDirectionEntity> listAll() {
        return jobDirectionMapper.selectList(new LambdaQueryWrapper<JobDirectionEntity>()
                .orderByAsc(JobDirectionEntity::getSortOrder)
                .orderByAsc(JobDirectionEntity::getId));
    }

    /**
     * Returns one direction by id.
     *
     * @param id direction id
     * @return direction entity, or null when absent
     */
    public JobDirectionEntity getById(Long id) {
        return jobDirectionMapper.selectById(id);
    }

    /**
     * Builds an id-indexed direction map.
     *
     * @return direction map without rows missing ids
     */
    public Map<Long, JobDirectionEntity> mapById() {
        return listAll().stream()
                .filter(direction -> direction.getId() != null)
                .collect(Collectors.toMap(JobDirectionEntity::getId, Function.identity(), (left, right) -> left));
    }
}
