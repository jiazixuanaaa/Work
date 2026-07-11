package com.example.boss.service;

import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.dto.CollectionTaskQueryRequest;
import com.example.boss.dto.CollectionTaskSummaryResponse;
import com.example.boss.dto.CreateCollectionTaskRequest;
import com.example.boss.dto.PageResponse;
import com.example.boss.dto.CollectionReadinessResponse;
import com.example.boss.dto.QuickStartCollectionRequest;

/**
 * Service for collection task creation, querying, resume, and cancellation.
 */
public interface CollectionTaskService {

    /**
     * Creates a manual collection task and initializes platform run rows.
     *
     * @param request create request
     * @return created task detail
     */
    CollectionTaskDetailResponse create(CreateCollectionTaskRequest request);

    /**
     * Creates a manual task covering all enabled platforms, directions, and search conditions.
     *
     * @param request optional quick start request
     * @return created task detail
     */
    CollectionTaskDetailResponse quickStart(QuickStartCollectionRequest request);

    /**
     * Returns whether the current configuration can start a full-range collection task.
     *
     * @return readiness summary
     */
    CollectionReadinessResponse readiness();

    /**
     * Creates a scheduled collection task and initializes platform run rows.
     *
     * @param targetLimit target job count limit for each run
     * @return created task detail
     */
    CollectionTaskDetailResponse createScheduled(Integer targetLimit);

    /**
     * Pages collection tasks.
     *
     * @param request query request
     * @return page response
     */
    PageResponse<CollectionTaskSummaryResponse> page(CollectionTaskQueryRequest request);

    /**
     * Gets one collection task detail.
     *
     * @param id task id
     * @return task detail
     */
    CollectionTaskDetailResponse detail(Long id);

    /**
     * Resumes a task waiting for manual handling.
     *
     * @param id task id
     * @return task detail after resume attempt
     */
    CollectionTaskDetailResponse resume(Long id);

    /**
     * Cancels a running or waiting task.
     *
     * @param id task id
     * @return task detail after cancellation
     */
    CollectionTaskDetailResponse cancel(Long id);
}
