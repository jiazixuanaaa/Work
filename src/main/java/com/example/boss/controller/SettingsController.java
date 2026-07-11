package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.AppSettingsResponse;
import com.example.boss.dto.LlmTestResponse;
import com.example.boss.dto.LlmTestRequest;
import com.example.boss.dto.SettingsOptionsResponse;
import com.example.boss.dto.UpdateAppSettingsRequest;
import com.example.boss.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for runtime application settings managed from the admin console.
 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    /**
     * Creates the settings controller.
     *
     * @param settingsService settings service
     */
    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    /**
     * Reads the current runtime settings.
     *
     * @return current settings response
     */
    @GetMapping
    public ApiResponse<AppSettingsResponse> current() {
        return ApiResponse.ok(settingsService.current());
    }

    /**
     * Reads supported runtime setting options.
     *
     * @return settings option metadata
     */
    @GetMapping("/options")
    public ApiResponse<SettingsOptionsResponse> options() {
        return ApiResponse.ok(settingsService.options());
    }

    /**
     * Tests draft or current LLM configuration without saving it.
     *
     * @param request optional draft LLM settings
     * @return LLM test result
     */
    @PostMapping("/llm/test")
    public ApiResponse<LlmTestResponse> testLlm(
            @Valid @RequestBody(required = false) LlmTestRequest request) {
        return ApiResponse.ok(settingsService.testLlm(request));
    }

    /**
     * Updates runtime settings and applies them without a restart.
     *
     * @param request update request
     * @return settings response after the update
     */
    @PutMapping
    public ApiResponse<AppSettingsResponse> update(@Valid @RequestBody UpdateAppSettingsRequest request) {
        return ApiResponse.ok(settingsService.update(request));
    }
}
