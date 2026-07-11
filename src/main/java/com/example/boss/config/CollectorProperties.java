package com.example.boss.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for recruiting platform collectors.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.collector")
public class CollectorProperties {

    private String dailyCron = "0 0 8 * * ?";

    private Integer targetLimit = 300;

    private Boolean headless = false;

    private Boolean realEnabled = false;

    private String userDataDir = "";

    private Integer pageTimeoutMs = 30000;

    private Boolean bossExternalEnabled = false;

    private String bossExternalCommand = "";

    private Integer bossExternalTimeoutMs = 120000;
}
