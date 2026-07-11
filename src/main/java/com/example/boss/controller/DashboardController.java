package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.DashboardOverviewResponse;
import com.example.boss.dto.DashboardQueryRequest;
import com.example.boss.dto.DirectionComparisonItemResponse;
import com.example.boss.dto.PlatformComparisonItemResponse;
import com.example.boss.service.DashboardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for market dashboard data.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * Creates the dashboard controller.
     *
     * @param dashboardService dashboard service
     */
    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Gets market dashboard overview.
     *
     * @param request dashboard query request
     * @return overview response
     */
    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewResponse> overview(@ModelAttribute DashboardQueryRequest request) {
        return ApiResponse.ok(dashboardService.overview(request));
    }

    /**
     * Lists platform comparison data.
     *
     * @param request dashboard query request
     * @return platform comparison response
     */
    @GetMapping("/platform-comparison")
    public ApiResponse<List<PlatformComparisonItemResponse>> platformComparison(
            @ModelAttribute DashboardQueryRequest request) {
        return ApiResponse.ok(dashboardService.platformComparison(request));
    }

    /**
     * Lists direction comparison data.
     *
     * @param request dashboard query request
     * @return direction comparison response
     */
    @GetMapping("/direction-comparison")
    public ApiResponse<List<DirectionComparisonItemResponse>> directionComparison(
            @ModelAttribute DashboardQueryRequest request) {
        return ApiResponse.ok(dashboardService.directionComparison(request));
    }
}
