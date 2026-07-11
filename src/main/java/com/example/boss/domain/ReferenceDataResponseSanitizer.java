package com.example.boss.domain;

import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.enums.CityScope;

/**
 * Sanitizes persisted reference-data rows before building API response objects.
 */
public final class ReferenceDataResponseSanitizer {

    /**
     * Prevents instantiation.
     */
    private ReferenceDataResponseSanitizer() {
    }

    /**
     * Checks whether a platform row has the identity required by the public contract.
     *
     * @param entity stored platform row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredPlatformFields(JobPlatformEntity entity) {
        return entity != null && entity.getId() != null;
    }

    /**
     * Checks whether a direction row has the identity required by the public contract.
     *
     * @param entity stored direction row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredDirectionFields(JobDirectionEntity entity) {
        return entity != null && entity.getId() != null;
    }

    /**
     * Checks whether a search condition row has required identity, enum, and timestamp fields.
     *
     * @param entity stored search condition row
     * @return true when the row can be exposed safely
     */
    public static boolean hasRequiredSearchConditionFields(SearchConditionEntity entity) {
        return entity != null
                && entity.getId() != null
                && entity.getDirectionId() != null
                && hasText(entity.getKeyword())
                && parseCityScope(entity.getCityScope()) != null
                && entity.getUpdatedAt() != null;
    }

    /**
     * Parses a stored city scope into the public enum contract.
     *
     * @param cityScope stored city scope value
     * @return parsed scope, or null when invalid
     */
    public static CityScope parseCityScope(String cityScope) {
        if (!hasText(cityScope)) {
            return null;
        }
        try {
            return CityScope.valueOf(cityScope.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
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
     * Converts a nullable stored integer into a response-safe integer.
     *
     * @param value stored integer value
     * @return zero when missing, otherwise the stored value
     */
    public static int zeroWhenNull(Integer value) {
        return value == null ? 0 : value;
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
     * Checks whether a stored text value has non-blank content.
     *
     * @param value stored text
     * @return true when text is non-blank
     */
    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
