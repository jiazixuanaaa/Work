package com.example.boss.service;

import com.example.boss.dto.DashboardOverviewResponse;
import com.example.boss.dto.DashboardQueryRequest;
import com.example.boss.dto.DirectionComparisonItemResponse;
import com.example.boss.dto.PlatformComparisonItemResponse;
import java.util.List;

/**
 * Service for dashboard overview and comparison data.
 */
public interface DashboardService {

    /**
     * Gets dashboard overview metrics.
     *
     * @param request dashboard query request
     * @return overview response
     */
    DashboardOverviewResponse overview(DashboardQueryRequest request);

    /**
     * Lists platform comparison items.
     *
     * @param request dashboard query request
     * @return platform comparison items
     */
    List<PlatformComparisonItemResponse> platformComparison(DashboardQueryRequest request);

    /**
     * Lists direction comparison items.
     *
     * @param request dashboard query request
     * @return direction comparison items
     */
    List<DirectionComparisonItemResponse> directionComparison(DashboardQueryRequest request);
}
