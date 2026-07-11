package com.example.boss.domain;

import com.example.boss.enums.TriggerType;
import org.springframework.util.StringUtils;

/**
 * Parses stored collection task trigger types into safe public enum values.
 */
public final class TriggerTypeSanitizer {

    /**
     * Prevents instantiation.
     */
    private TriggerTypeSanitizer() {
    }

    /**
     * Parses a stored trigger type and treats dirty values as manual for stable responses.
     *
     * @param triggerType stored trigger type
     * @return parsed trigger type, or manual when missing or invalid
     */
    public static TriggerType manualWhenInvalid(String triggerType) {
        if (!StringUtils.hasText(triggerType)) {
            return TriggerType.MANUAL;
        }
        try {
            return TriggerType.valueOf(triggerType.trim());
        } catch (IllegalArgumentException exception) {
            return TriggerType.MANUAL;
        }
    }
}
