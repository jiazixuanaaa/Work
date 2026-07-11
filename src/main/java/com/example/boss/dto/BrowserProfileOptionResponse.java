package com.example.boss.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One locally detected browser user-data directory that can be selected for authorized collection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BrowserProfileOptionResponse {

    private String browserCode;

    private String browserName;

    private String userDataDir;

    private Boolean recommended;

    private String setupHint;
}
