package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.JobDetailResponse;
import com.example.boss.dto.JobQueryRequest;
import com.example.boss.dto.JobSummaryResponse;
import com.example.boss.dto.PageResponse;
import com.example.boss.service.JobQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for collected job posting queries.
 */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobQueryService jobQueryService;

    /**
     * Creates the job controller.
     *
     * @param jobQueryService job query service
     */
    public JobController(JobQueryService jobQueryService) {
        this.jobQueryService = jobQueryService;
    }

    /**
     * Pages collected job postings.
     *
     * @param request query request
     * @return job page response
     */
    @GetMapping
    public ApiResponse<PageResponse<JobSummaryResponse>> page(@ModelAttribute JobQueryRequest request) {
        return ApiResponse.ok(jobQueryService.page(request));
    }

    /**
     * Gets one collected job detail.
     *
     * @param id job id
     * @return job detail response
     */
    @GetMapping("/{id}")
    public ApiResponse<JobDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(jobQueryService.detail(id));
    }
}
