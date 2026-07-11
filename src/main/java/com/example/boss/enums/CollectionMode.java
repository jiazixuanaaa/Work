package com.example.boss.enums;

/**
 * Runtime mode used to collect jobs from one recruiting platform.
 */
public enum CollectionMode {

    /**
     * Reuses an authorized local browser profile through Playwright.
     */
    AUTHORIZED_BROWSER,

    /**
     * Executes a configured local worker process and consumes its JSON output.
     */
    EXTERNAL_WORKER
}
