package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.GenerateLearningRecommendationRequest;
import com.example.boss.dto.LearningPlanItemResponse;
import com.example.boss.dto.LearningPlanQueryRequest;
import com.example.boss.dto.LearningRecommendationQueryRequest;
import com.example.boss.dto.LearningRecommendationResponse;
import com.example.boss.service.LearningPlanService;
import com.example.boss.service.LearningRecommendationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for learning recommendations and learning plans.
 */
@RestController
@RequestMapping("/api/learning")
public class LearningController {

    private final LearningRecommendationService learningRecommendationService;

    private final LearningPlanService learningPlanService;

    /**
     * Creates the learning controller.
     *
     * @param learningRecommendationService recommendation service
     * @param learningPlanService plan service
     */
    public LearningController(LearningRecommendationService learningRecommendationService,
                              LearningPlanService learningPlanService) {
        this.learningRecommendationService = learningRecommendationService;
        this.learningPlanService = learningPlanService;
    }

    /**
     * Lists stored learning recommendations.
     *
     * @param request recommendation query request
     * @return recommendation response list
     */
    @GetMapping("/recommendations")
    public ApiResponse<List<LearningRecommendationResponse>> recommendations(
            @ModelAttribute LearningRecommendationQueryRequest request) {
        return ApiResponse.ok(learningRecommendationService.list(request));
    }

    /**
     * Generates learning recommendations from market statistics.
     *
     * @param request generation request
     * @return generated recommendation response list
     */
    @PostMapping("/recommendations/generate")
    public ApiResponse<List<LearningRecommendationResponse>> generateRecommendations(
            @RequestBody GenerateLearningRecommendationRequest request) {
        return ApiResponse.ok(learningRecommendationService.generate(request));
    }

    /**
     * Lists generated learning plan items.
     *
     * @param request learning plan query request
     * @return learning plan item response list
     */
    @GetMapping("/plan")
    public ApiResponse<List<LearningPlanItemResponse>> plan(@ModelAttribute LearningPlanQueryRequest request) {
        return ApiResponse.ok(learningPlanService.list(request));
    }
}
