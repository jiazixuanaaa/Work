package com.example.boss.domain;

import com.example.boss.entity.LearningPlanItemEntity;
import com.example.boss.entity.LearningRecommendationEntity;
import com.example.boss.entity.PersonalSkillProfileEntity;
import com.example.boss.enums.LearningItemStatus;
import com.example.boss.enums.SkillCategory;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Sanitizes persisted learning and personal skill rows before building API response objects.
 */
public final class LearningResponseSanitizer {

    private static final int MIN_LEVEL = 0;

    private static final int MAX_LEVEL = 5;

    private static final int MIN_WEEK_NO = 1;

    private static final int MAX_WEEK_NO = 12;

    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;

    private static final BigDecimal MAX_SCORE = BigDecimal.valueOf(100);

    /**
     * Prevents instantiation.
     */
    private LearningResponseSanitizer() {
    }

    /**
     * Checks whether a stored recommendation can satisfy required response identity fields.
     *
     * @param entity stored recommendation row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredRecommendationFields(LearningRecommendationEntity entity) {
        return entity != null
                && entity.getId() != null
                && entity.getDirectionId() != null
                && hasText(entity.getSkillName())
                && hasText(entity.getNormalizedName())
                && parseSkillCategory(entity.getCategory()) != null
                && entity.getStatStartDate() != null
                && entity.getStatEndDate() != null
                && entity.getGeneratedAt() != null;
    }

    /**
     * Checks whether a stored learning plan row can satisfy required response identity fields.
     *
     * @param entity stored plan item row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredPlanItemFields(LearningPlanItemEntity entity) {
        return entity != null
                && entity.getId() != null
                && entity.getDirectionId() != null
                && isValidWeekNo(entity.getWeekNo())
                && hasText(entity.getSkillName())
                && hasText(entity.getNormalizedName())
                && parseLearningItemStatus(entity.getStatus()) != null
                && entity.getPlannedStartDate() != null
                && entity.getPlannedEndDate() != null;
    }

    /**
     * Checks whether a stored personal skill row can satisfy required response identity fields.
     *
     * @param entity stored personal skill row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredPersonalSkillFields(PersonalSkillProfileEntity entity) {
        return entity != null
                && entity.getId() != null
                && hasText(entity.getSkillName())
                && hasText(entity.getNormalizedName())
                && parseSkillCategory(entity.getCategory()) != null
                && entity.getUpdatedAt() != null;
    }

    /**
     * Checks whether a personal skill row has the key required for recommendation scoring.
     *
     * @param entity stored personal skill row
     * @return true when the row can participate in scoring lookups
     */
    public static boolean hasPersonalSkillScoringKey(PersonalSkillProfileEntity entity) {
        return entity != null && hasText(entity.getNormalizedName());
    }

    /**
     * Parses a stored skill category into the public enum contract.
     *
     * @param category stored category value
     * @return parsed category, or null when invalid
     */
    public static SkillCategory parseSkillCategory(String category) {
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
     * Parses a stored learning item status into the public enum contract.
     *
     * @param status stored status value
     * @return parsed status, or null when invalid
     */
    public static LearningItemStatus parseLearningItemStatus(String status) {
        if (!hasText(status)) {
            return null;
        }
        try {
            return LearningItemStatus.valueOf(status.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Converts a possibly missing or out-of-range skill level into the 0-5 response range.
     *
     * @param value stored skill level
     * @return bounded skill level
     */
    public static int boundedLevel(Integer value) {
        if (value == null) {
            return MIN_LEVEL;
        }
        return Math.max(MIN_LEVEL, Math.min(value, MAX_LEVEL));
    }

    /**
     * Converts a possibly missing or out-of-range score into the 0-100 response range.
     *
     * @param value stored score
     * @return bounded score with two decimal places
     */
    public static BigDecimal boundedScore(BigDecimal value) {
        BigDecimal safeValue = value == null ? BigDecimal.ZERO : value;
        if (safeValue.compareTo(MIN_SCORE) < 0) {
            safeValue = MIN_SCORE;
        }
        if (safeValue.compareTo(MAX_SCORE) > 0) {
            safeValue = MAX_SCORE;
        }
        return safeValue.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Converts a nullable stored boolean into a conservative response value.
     *
     * @param value stored boolean value
     * @return false when missing, otherwise the stored value
     */
    public static boolean falseWhenNull(Boolean value) {
        return Boolean.TRUE.equals(value);
    }

    /**
     * Trims a response text field and returns an empty string for null.
     *
     * @param value stored text
     * @return response-safe text
     */
    public static String textOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * Checks whether a stored week number is in the public 12-week route range.
     *
     * @param weekNo stored week number
     * @return true when the week number can be exposed safely
     */
    private static boolean isValidWeekNo(Integer weekNo) {
        return weekNo != null && weekNo >= MIN_WEEK_NO && weekNo <= MAX_WEEK_NO;
    }

    /**
     * Checks whether a stored text value has non-blank content.
     *
     * @param value stored text
     * @return true when text is non-blank
     */
    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
