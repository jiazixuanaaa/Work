package com.example.boss.domain;

import com.example.boss.entity.DailySkillStatEntity;
import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Sanitizes persisted skill statistic rows before building API response objects.
 */
public final class SkillStatResponseSanitizer {

    private static final BigDecimal MIN_CONFIDENCE = BigDecimal.ZERO;

    private static final BigDecimal MAX_CONFIDENCE = BigDecimal.ONE;

    /**
     * Prevents instantiation.
     */
    private SkillStatResponseSanitizer() {
    }

    /**
     * Checks whether a statistic row contains the required fields needed by OpenAPI response contracts.
     *
     * @param stat persisted daily skill statistic row
     * @return true when the row can safely be used in skill responses
     */
    public static boolean hasRequiredSkillFields(DailySkillStatEntity stat) {
        return stat != null
                && stat.getStatDate() != null
                && hasText(stat.getSkillName())
                && hasText(stat.getNormalizedName())
                && parseCategory(stat.getCategory()) != null;
    }

    /**
     * Parses a stored category into the public enum contract.
     *
     * @param category stored category value
     * @return parsed category, or null when the value is not a valid enum
     */
    public static SkillCategory parseCategory(String category) {
        if (!hasText(category)) {
            return null;
        }
        try {
            return SkillCategory.valueOf(category.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Converts a possibly null or negative count into a response-safe count.
     *
     * @param value stored count
     * @return non-negative count
     */
    public static int nonNegativeCount(Integer value) {
        return value == null || value < 0 ? 0 : value;
    }

    /**
     * Converts a possibly invalid confidence value into the 0-1 response range.
     *
     * @param value stored confidence
     * @return confidence clamped to 0-1 with four decimal places
     */
    public static BigDecimal boundedConfidence(BigDecimal value) {
        BigDecimal safeValue = value == null ? BigDecimal.ZERO : value;
        if (safeValue.compareTo(MIN_CONFIDENCE) < 0) {
            safeValue = MIN_CONFIDENCE;
        }
        if (safeValue.compareTo(MAX_CONFIDENCE) > 0) {
            safeValue = MAX_CONFIDENCE;
        }
        return safeValue.setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * Trims a response text field that has already passed required-field validation.
     *
     * @param value stored text
     * @return trimmed text, or empty string when null
     */
    public static String requiredText(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
