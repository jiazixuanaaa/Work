package com.example.boss.domain;

import com.example.boss.enums.TaskStatus;
import org.springframework.util.StringUtils;

/**
 * Parses stored collection task statuses into safe public enum values.
 */
public final class TaskStatusSanitizer {

    /**
     * Prevents instantiation.
     */
    private TaskStatusSanitizer() {
    }

    /**
     * Parses a stored task status and returns a fallback when the stored value is missing or invalid.
     *
     * @param status stored task status
     * @param fallback fallback status for dirty data
     * @return parsed status or fallback
     */
    public static TaskStatus parseOrDefault(String status, TaskStatus fallback) {
        if (!StringUtils.hasText(status)) {
            return fallback;
        }
        try {
            return TaskStatus.valueOf(status.trim());
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }

    /**
     * Parses a stored task status and treats dirty values as failed for safe response and action handling.
     *
     * @param status stored task status
     * @return parsed status, or failed when missing or invalid
     */
    public static TaskStatus failedWhenInvalid(String status) {
        return parseOrDefault(status, TaskStatus.FAILED);
    }
}
