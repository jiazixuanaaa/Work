package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.PlatformResponse;
import com.example.boss.service.PlatformService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for recruiting platform dictionaries.
 */
@RestController
@RequestMapping("/api/platforms")
public class PlatformController {

    private final PlatformService platformService;

    /**
     * Creates the platform controller.
     *
     * @param platformService platform service
     */
    public PlatformController(PlatformService platformService) {
        this.platformService = platformService;
    }

    /**
     * Lists recruiting platforms.
     *
     * @return platform list response
     */
    @GetMapping
    public ApiResponse<List<PlatformResponse>> list() {
        return ApiResponse.ok(platformService.list());
    }
}
