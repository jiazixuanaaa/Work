package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.CollectionReadinessResponse;
import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.dto.CollectionTaskQueryRequest;
import com.example.boss.dto.CollectionTaskSummaryResponse;
import com.example.boss.dto.CreateCollectionTaskRequest;
import com.example.boss.dto.PageResponse;
import com.example.boss.dto.QuickStartCollectionRequest;
import com.example.boss.service.CollectionTaskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for collection task operations.
 */
@RestController
@RequestMapping("/api/collection/tasks")
public class CollectionTaskController {

    private final CollectionTaskService collectionTaskService;

    /**
     * Creates the collection task controller.
     *
     * @param collectionTaskService collection task service
     */
    public CollectionTaskController(CollectionTaskService collectionTaskService) {
        this.collectionTaskService = collectionTaskService;
    }

    /**
     * Creates a manual collection task.
     *
     * @param request create request
     * @return created task detail response
     */
    @PostMapping
    public ApiResponse<CollectionTaskDetailResponse> create(@Valid @RequestBody CreateCollectionTaskRequest request) {
        return ApiResponse.ok(collectionTaskService.create(request));
    }

    /**
     * Creates a full-range manual collection task using all enabled configuration.
     *
     * @param request optional quick start request
     * @return created task detail response
     */
    @PostMapping("/quick-start")
    public ApiResponse<CollectionTaskDetailResponse> quickStart(
            @Valid @RequestBody(required = false) QuickStartCollectionRequest request) {
        return ApiResponse.ok(collectionTaskService.quickStart(request));
    }

    /**
     * Reads whether current configuration can start a full-range collection task.
     *
     * @return collection readiness response
     */
    @GetMapping("/readiness")
    public ApiResponse<CollectionReadinessResponse> readiness() {
        return ApiResponse.ok(collectionTaskService.readiness());
    }

    /**
     * Pages collection tasks.
     *
     * @param request query request
     * @return task page response
     */
    @GetMapping
    public ApiResponse<PageResponse<CollectionTaskSummaryResponse>> page(
            @ModelAttribute CollectionTaskQueryRequest request) {
        return ApiResponse.ok(collectionTaskService.page(request));
    }

    /**
     * Gets one collection task detail.
     *
     * @param id task id
     * @return task detail response
     */
    @GetMapping("/{id}")
    public ApiResponse<CollectionTaskDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(collectionTaskService.detail(id));
    }

    /**
     * Resumes a waiting collection task.
     *
     * @param id task id
     * @return resumed task detail response
     */
    @PostMapping("/{id}/resume")
    public ApiResponse<CollectionTaskDetailResponse> resume(@PathVariable Long id) {
        return ApiResponse.ok(collectionTaskService.resume(id));
    }

    /**
     * Cancels a running or waiting collection task.
     *
     * @param id task id
     * @return canceled task detail response
     */
    @PostMapping("/{id}/cancel")
    public ApiResponse<CollectionTaskDetailResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(collectionTaskService.cancel(id));
    }
}
