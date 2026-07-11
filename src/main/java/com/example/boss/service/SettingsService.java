package com.example.boss.service;

import com.example.boss.dto.AppSettingsResponse;
import com.example.boss.dto.LlmTestResponse;
import com.example.boss.dto.LlmTestRequest;
import com.example.boss.dto.SettingsOptionsResponse;
import com.example.boss.dto.UpdateAppSettingsRequest;

/**
 * Service for reading and updating runtime application settings.
 */
public interface SettingsService {

    /**
     * Returns the current runtime settings for the admin console.
     *
     * @return current settings response
     */
    AppSettingsResponse current();

    /**
     * Applies non-null settings from the request, persists them, and updates live configuration
     * so changes take effect without a restart.
     *
     * @param request update request
     * @return settings response after the update
     */
    AppSettingsResponse update(UpdateAppSettingsRequest request);

    /**
     * Returns supported configuration options for the settings page.
     *
     * @return settings option metadata
     */
    SettingsOptionsResponse options();

    /**
     * Tests draft LLM settings with a small extraction prompt without persisting them.
     *
     * @param request optional draft settings; null fields use current runtime values
     * @return LLM test result
     */
    LlmTestResponse testLlm(LlmTestRequest request);
}
