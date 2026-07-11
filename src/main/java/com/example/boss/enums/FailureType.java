package com.example.boss.enums;

/**
 * Failure categories for platform collection runs.
 */
public enum FailureType {

    /**
     * Platform login is required.
     */
    LOGIN_REQUIRED,

    /**
     * Captcha blocks automatic progress.
     */
    CAPTCHA_REQUIRED,

    /**
     * Platform access is limited.
     */
    ACCESS_LIMITED,

    /**
     * Page structure no longer matches the collector.
     */
    PAGE_STRUCTURE_CHANGED,

    /**
     * Network request failed.
     */
    NETWORK_ERROR,

    /**
     * Unknown failure.
     */
    UNKNOWN
}
