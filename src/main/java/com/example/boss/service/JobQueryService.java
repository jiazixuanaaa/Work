package com.example.boss.service;

import com.example.boss.dto.JobDetailResponse;
import com.example.boss.dto.JobQueryRequest;
import com.example.boss.dto.JobSummaryResponse;
import com.example.boss.dto.PageResponse;

/**
 * Service for querying collected job postings.
 */
public interface JobQueryService {

    /**
     * Pages job postings by market filters.
     *
     * @param request query request
     * @return job page response
     */
    PageResponse<JobSummaryResponse> page(JobQueryRequest request);

    /**
     * Gets one job detail.
     *
     * @param id job id
     * @return job detail
     */
    JobDetailResponse detail(Long id);
}
