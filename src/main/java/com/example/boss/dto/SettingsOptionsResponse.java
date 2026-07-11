package com.example.boss.dto;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Runtime configuration option metadata used by the settings page.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SettingsOptionsResponse {

    private List<LlmProviderOptionResponse> llmProviders;

    private List<BrowserProfileOptionResponse> browserProfiles;

    private String browserProfileDiscoveryMessage;

    private List<String> collectionPlatformNames;

    private List<CollectionPlatformOptionResponse> collectionPlatforms;

    private List<String> bossExternalCollectorCommandExamples;

    private String bossExternalCollectorOutputContract;
}
