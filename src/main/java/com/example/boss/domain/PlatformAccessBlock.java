package com.example.boss.domain;

import com.example.boss.enums.FailureType;

/**
 * Result of detecting whether a recruitment platform page is blocked by login, captcha, or access controls.
 *
 * @param blocked true when collection must stop and wait for manual action
 * @param failureType failure type to write into the collection run
 * @param message operator-facing reason for the block
 */
public record PlatformAccessBlock(boolean blocked, FailureType failureType, String message) {

    /**
     * Creates a non-blocked result.
     *
     * @return access block result
     */
    public static PlatformAccessBlock allowed() {
        return new PlatformAccessBlock(false, null, "");
    }

    /**
     * Creates a blocked result.
     *
     * @param failureType failure type
     * @param message operator-facing reason
     * @return access block result
     */
    public static PlatformAccessBlock blocked(FailureType failureType, String message) {
        return new PlatformAccessBlock(true, failureType, message);
    }
}
