package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.SkillRankingItemResponse;
import com.example.boss.dto.SkillRankingQueryRequest;
import com.example.boss.dto.SkillTrendQueryRequest;
import com.example.boss.dto.SkillTrendSeriesResponse;
import com.example.boss.service.SkillQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for market skill ranking and trend queries.
 */
@RestController
@RequestMapping("/api/skills")
public class SkillController {

    private final SkillQueryService skillQueryService;

    /**
     * Creates the skill controller.
     *
     * @param skillQueryService skill query service
     */
    public SkillController(SkillQueryService skillQueryService) {
        this.skillQueryService = skillQueryService;
    }

    /**
     * Lists skill ranking items.
     *
     * @param request ranking query request
     * @return skill ranking response
     */
    @GetMapping("/ranking")
    public ApiResponse<List<SkillRankingItemResponse>> ranking(@ModelAttribute SkillRankingQueryRequest request) {
        return ApiResponse.ok(skillQueryService.ranking(request));
    }

    /**
     * Lists skill trend series.
     *
     * @param request trend query request
     * @return skill trend response
     */
    @GetMapping("/trends")
    public ApiResponse<List<SkillTrendSeriesResponse>> trends(@ModelAttribute SkillTrendQueryRequest request) {
        return ApiResponse.ok(skillQueryService.trends(request));
    }
}
