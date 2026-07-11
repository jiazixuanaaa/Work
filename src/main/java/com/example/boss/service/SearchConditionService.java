package com.example.boss.service;

import com.example.boss.dto.SearchConditionQueryRequest;
import com.example.boss.dto.SearchConditionRequest;
import com.example.boss.dto.SearchConditionResponse;
import java.util.List;

/**
 * Service for managing job search conditions.
 */
public interface SearchConditionService {

    /**
     * Lists search conditions by optional filters.
     *
     * @param request query request
     * @return search condition response list
     */
    List<SearchConditionResponse> list(SearchConditionQueryRequest request);

    /**
     * Creates a search condition.
     *
     * @param request create request
     * @return created search condition response
     */
    SearchConditionResponse create(SearchConditionRequest request);

    /**
     * Updates a search condition.
     *
     * @param id search condition id
     * @param request update request
     * @return updated search condition response
     */
    SearchConditionResponse update(Long id, SearchConditionRequest request);
}
