package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.boss.entity.CollectionTaskEntity;
import com.example.boss.entity.CollectionTaskRunEntity;
import com.example.boss.enums.TaskStatus;
import com.example.boss.mapper.CollectionTaskMapper;
import com.example.boss.mapper.CollectionTaskRunMapper;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for collection task headers and run rows.
 */
@Repository
public class CollectionTaskRepository {

    private final CollectionTaskMapper collectionTaskMapper;

    private final CollectionTaskRunMapper collectionTaskRunMapper;

    /**
     * Creates the collection task repository.
     *
     * @param collectionTaskMapper collection task mapper
     * @param collectionTaskRunMapper collection task run mapper
     */
    public CollectionTaskRepository(CollectionTaskMapper collectionTaskMapper,
                                    CollectionTaskRunMapper collectionTaskRunMapper) {
        this.collectionTaskMapper = collectionTaskMapper;
        this.collectionTaskRunMapper = collectionTaskRunMapper;
    }

    /**
     * Inserts a collection task header.
     *
     * @param entity collection task entity
     */
    public void insertTask(CollectionTaskEntity entity) {
        collectionTaskMapper.insert(entity);
    }

    /**
     * Updates a collection task header by id.
     *
     * @param entity collection task entity
     */
    public void updateTask(CollectionTaskEntity entity) {
        collectionTaskMapper.updateById(entity);
    }

    /**
     * Gets a collection task by id.
     *
     * @param id task id
     * @return task entity, or null when absent
     */
    public CollectionTaskEntity getTask(Long id) {
        return collectionTaskMapper.selectById(id);
    }

    /**
     * Pages collection tasks by optional status and date filters.
     *
     * @param pageNo page number starting from 1
     * @param pageSize page size
     * @param status optional task status
     * @param startDate optional start date
     * @param endDate optional end date
     * @return page result
     */
    public Page<CollectionTaskEntity> pageTasks(Integer pageNo,
                                                Integer pageSize,
                                                TaskStatus status,
                                                LocalDate startDate,
                                                LocalDate endDate) {
        LambdaQueryWrapper<CollectionTaskEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, CollectionTaskEntity::getStatus, status == null ? null : status.name())
                .ge(startDate != null, CollectionTaskEntity::getTaskDate, startDate)
                .le(endDate != null, CollectionTaskEntity::getTaskDate, endDate)
                .orderByDesc(CollectionTaskEntity::getCreatedAt)
                .orderByDesc(CollectionTaskEntity::getId);
        return collectionTaskMapper.selectPage(Page.of(pageNo, pageSize), wrapper);
    }

    /**
     * Inserts collection task run rows.
     *
     * @param entities run entities
     */
    public void insertRuns(List<CollectionTaskRunEntity> entities) {
        for (CollectionTaskRunEntity entity : entities) {
            collectionTaskRunMapper.insert(entity);
        }
    }

    /**
     * Lists run rows for one task.
     *
     * @param taskId task id
     * @return ordered run rows
     */
    public List<CollectionTaskRunEntity> listRunsByTaskId(Long taskId) {
        return collectionTaskRunMapper.selectList(new LambdaQueryWrapper<CollectionTaskRunEntity>()
                .eq(CollectionTaskRunEntity::getTaskId, taskId)
                .orderByAsc(CollectionTaskRunEntity::getPlatformId)
                .orderByAsc(CollectionTaskRunEntity::getDirectionId)
                .orderByAsc(CollectionTaskRunEntity::getSearchConditionId)
                .orderByAsc(CollectionTaskRunEntity::getId));
    }

    /**
     * Updates one run row by id.
     *
     * @param entity run entity
     */
    public void updateRun(CollectionTaskRunEntity entity) {
        collectionTaskRunMapper.updateById(entity);
    }
}
