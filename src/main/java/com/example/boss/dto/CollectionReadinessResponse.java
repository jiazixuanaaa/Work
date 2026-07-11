package com.example.boss.dto;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Readiness summary for one-click full-range collection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionReadinessResponse {

    private Boolean canStartTask;

    private Boolean canCreateTask;

    private Boolean readyForRealCollection;

    private Boolean realCollectionEnabled;

    private Boolean browserUserDataDirConfigured;

    private Boolean browserUserDataDirExists;

    private Boolean browserUserDataDirReadable;

    private Boolean browserWindowVisible;

    private Boolean bossExternalCollectorEnabled;

    private Boolean bossExternalCollectorCommandConfigured;

    private Boolean bossExternalCollectorCommandAvailable;

    private String bossExternalCollectorCommandCheckMessage;

    private String browserUserDataDir;

    private Integer enabledPlatformCount;

    private Integer enabledDirectionCount;

    private Integer enabledSearchConditionCount;

    private Integer plannedRunCount;

    private Integer defaultTargetLimit;

    private List<String> platformNames;

    private List<String> directionNames;

    private List<PlatformCollectionReadinessResponse> platformReadiness;

    private List<String> blockingReasons;

    private List<String> warnings;

    private List<String> nextActions;
}
