package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.SearchConditionQueryRequest;
import com.example.boss.dto.SearchConditionRequest;
import com.example.boss.dto.SearchConditionResponse;
import com.example.boss.service.SearchConditionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for search condition management.
 */
@RestController
@RequestMapping("/api/search-conditions")
public class SearchConditionController {

    private final SearchConditionService searchConditionService;

    /**
     * Creates the search condition controller.
     *
     * @param searchConditionService search condition service
     */
    public SearchConditionController(SearchConditionService searchConditionService) {
        this.searchConditionService = searchConditionService;
    }

    /**
     * Lists search conditions.
     *
     * @param request query request
     * @return search condition list response
     */
    @GetMapping
    public ApiResponse<List<SearchConditionResponse>> list(@ModelAttribute SearchConditionQueryRequest request) {
        return ApiResponse.ok(searchConditionService.list(request));
    }

    /**
     * Creates a search condition.
     *
     * @param request create request
     * @return created search condition response
     */
    @PostMapping
    public ApiResponse<SearchConditionResponse> create(@Valid @RequestBody SearchConditionRequest request) {
        return ApiResponse.ok(searchConditionService.create(request));
    }

    /**
     * Updates a search condition.
     *
     * @param id search condition id
     * @param request update request
     * @return updated search condition response
     */
    @PutMapping("/{id}")
    public ApiResponse<SearchConditionResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody SearchConditionRequest request) {
        return ApiResponse.ok(searchConditionService.update(id, request));
    }
}
