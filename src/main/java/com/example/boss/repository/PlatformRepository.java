package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.mapper.JobPlatformMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for recruiting platforms.
 */
@Repository
public class PlatformRepository {

    private final JobPlatformMapper jobPlatformMapper;

    /**
     * Creates the platform repository.
     *
     * @param jobPlatformMapper platform mapper
     */
    public PlatformRepository(JobPlatformMapper jobPlatformMapper) {
        this.jobPlatformMapper = jobPlatformMapper;
    }

    /**
     * Lists platforms ordered for frontend display.
     *
     * @return ordered platform entities
     */
    public List<JobPlatformEntity> listAll() {
        return jobPlatformMapper.selectList(new LambdaQueryWrapper<JobPlatformEntity>()
                .orderByAsc(JobPlatformEntity::getSortOrder)
                .orderByAsc(JobPlatformEntity::getId));
    }

    /**
     * Returns one platform by id.
     *
     * @param id platform id
     * @return platform entity, or null when absent
     */
    public JobPlatformEntity getById(Long id) {
        return jobPlatformMapper.selectById(id);
    }

    /**
     * Builds an id-indexed platform map.
     *
     * @return platform map without rows missing ids
     */
    public Map<Long, JobPlatformEntity> mapById() {
        return listAll().stream()
                .filter(platform -> platform.getId() != null)
                .collect(Collectors.toMap(JobPlatformEntity::getId, Function.identity(), (left, right) -> left));
    }
}
