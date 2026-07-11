package com.example.boss.dto;

import com.example.boss.enums.CollectionMode;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Supported collection modes and setup guidance for one recruiting platform.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionPlatformOptionResponse {

    private String code;

    private String name;

    private List<CollectionMode> supportedModes;

    private CollectionMode recommendedMode;

    private Boolean requiresAuthorizedBrowser;

    private Boolean externalWorkerAvailable;

    private String setupSummary;
}
