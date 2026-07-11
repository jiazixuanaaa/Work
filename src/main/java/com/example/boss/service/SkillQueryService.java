package com.example.boss.service;

import com.example.boss.dto.SkillRankingItemResponse;
import com.example.boss.dto.SkillRankingQueryRequest;
import com.example.boss.dto.SkillTrendQueryRequest;
import com.example.boss.dto.SkillTrendSeriesResponse;
import java.util.List;

/**
 * Service for querying market skill ranking and trend data.
 */
public interface SkillQueryService {

    /**
     * Lists aggregated skill ranking items.
     *
     * @param request ranking query request
     * @return ranking items
     */
    List<SkillRankingItemResponse> ranking(SkillRankingQueryRequest request);

    /**
     * Lists date trend series for requested skills.
     *
     * @param request trend query request
     * @return trend series
     */
    List<SkillTrendSeriesResponse> trends(SkillTrendQueryRequest request);
}
