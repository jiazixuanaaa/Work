package com.example.boss.dto;

import com.example.boss.enums.CollectionMode;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Real-collection readiness for one enabled recruiting platform.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PlatformCollectionReadinessResponse {

    private Long platformId;

    private String platformCode;

    private String platformName;

    private CollectionMode collectionMode;

    private Boolean ready;

    private String statusMessage;

    private String nextAction;
}
