package com.example.boss.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for collection run metric sanitization rules.
 */
class CollectionRunMetricSanitizerTests {

    /**
     * Verifies null collector counts are treated as zero.
     */
    @Test
    void nullCountsBecomeZero() {
        assertThat(CollectionRunMetricSanitizer.nonNegativeCount(null)).isZero();
    }

    /**
     * Verifies negative collector counts are treated as zero.
     */
    @Test
    void negativeCountsBecomeZero() {
        assertThat(CollectionRunMetricSanitizer.nonNegativeCount(-1)).isZero();
        assertThat(CollectionRunMetricSanitizer.nonNegativeCount(Integer.MIN_VALUE)).isZero();
    }

    /**
     * Verifies valid non-negative collector counts are preserved.
     */
    @Test
    void nonNegativeCountsArePreserved() {
        assertThat(CollectionRunMetricSanitizer.nonNegativeCount(0)).isZero();
        assertThat(CollectionRunMetricSanitizer.nonNegativeCount(12)).isEqualTo(12);
    }
}
