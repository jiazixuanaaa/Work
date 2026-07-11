package com.example.boss.service;

import com.example.boss.dto.LearningPlanItemResponse;
import com.example.boss.dto.LearningPlanQueryRequest;
import java.util.List;

/**
 * Service for querying generated learning plan items.
 */
public interface LearningPlanService {

    /**
     * Lists the current learning plan for one direction.
     *
     * @param request learning plan query request
     * @return learning plan items
     */
    List<LearningPlanItemResponse> list(LearningPlanQueryRequest request);
}
