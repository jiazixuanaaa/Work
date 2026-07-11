package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.DirectionResponse;
import com.example.boss.service.DirectionService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for target job direction dictionaries.
 */
@RestController
@RequestMapping("/api/directions")
public class DirectionController {

    private final DirectionService directionService;

    /**
     * Creates the direction controller.
     *
     * @param directionService direction service
     */
    public DirectionController(DirectionService directionService) {
        this.directionService = directionService;
    }

    /**
     * Lists target job directions.
     *
     * @return direction list response
     */
    @GetMapping
    public ApiResponse<List<DirectionResponse>> list() {
        return ApiResponse.ok(directionService.list());
    }
}
