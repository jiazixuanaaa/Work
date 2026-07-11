package com.example.boss.domain;

/**
 * Sanitizes numeric metrics reported by platform collectors before persistence or aggregation.
 */
public final class CollectionRunMetricSanitizer {

    /**
     * Prevents instantiation.
     */
    private CollectionRunMetricSanitizer() {
    }

    /**
     * Converts nullable or invalid collector counts into a non-negative count.
     *
     * @param value raw collector count
     * @return zero when null or negative, otherwise the original value
     */
    public static int nonNegativeCount(Integer value) {
        if (value == null || value < 0) {
            return 0;
        }
        return value;
    }
}
