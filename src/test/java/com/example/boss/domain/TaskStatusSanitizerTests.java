package com.example.boss.domain;

import com.example.boss.enums.TaskStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for persisted task status parsing.
 */
class TaskStatusSanitizerTests {

    /**
     * Verifies valid stored statuses are parsed after trimming.
     */
    @Test
    void parseOrDefaultParsesTrimmedStatus() {
        assertThat(TaskStatusSanitizer.parseOrDefault(" SUCCESS ", TaskStatus.FAILED))
                .isEqualTo(TaskStatus.SUCCESS);
    }

    /**
     * Verifies invalid statuses use the requested fallback.
     */
    @Test
    void parseOrDefaultUsesFallbackForInvalidStatus() {
        assertThat(TaskStatusSanitizer.parseOrDefault("BROKEN", TaskStatus.PENDING))
                .isEqualTo(TaskStatus.PENDING);
    }

    /**
     * Verifies missing statuses are treated as failed by the default task response rule.
     */
    @Test
    void failedWhenInvalidReturnsFailedForMissingStatus() {
        assertThat(TaskStatusSanitizer.failedWhenInvalid(null)).isEqualTo(TaskStatus.FAILED);
        assertThat(TaskStatusSanitizer.failedWhenInvalid(" ")).isEqualTo(TaskStatus.FAILED);
    }
}
