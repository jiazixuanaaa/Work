package com.example.boss.service;

import com.example.boss.dto.GenerateLearningRecommendationRequest;
import com.example.boss.dto.LearningRecommendationQueryRequest;
import com.example.boss.dto.LearningRecommendationResponse;
import java.util.List;

/**
 * Service for querying and generating learning recommendations.
 */
public interface LearningRecommendationService {

    /**
     * Lists stored recommendations for one statistic window.
     *
     * @param request recommendation query request
     * @return stored recommendation responses
     */
    List<LearningRecommendationResponse> list(LearningRecommendationQueryRequest request);

    /**
     * Generates recommendations and a learning plan from market statistics.
     *
     * @param request generation request
     * @return generated recommendation responses
     */
    List<LearningRecommendationResponse> generate(GenerateLearningRecommendationRequest request);
}
