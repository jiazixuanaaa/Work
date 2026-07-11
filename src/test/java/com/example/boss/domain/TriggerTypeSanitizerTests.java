package com.example.boss.domain;

import com.example.boss.enums.TriggerType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for persisted trigger type parsing.
 */
class TriggerTypeSanitizerTests {

    /**
     * Verifies valid stored trigger types are parsed after trimming.
     */
    @Test
    void manualWhenInvalidParsesTrimmedTriggerType() {
        assertThat(TriggerTypeSanitizer.manualWhenInvalid(" SCHEDULED "))
                .isEqualTo(TriggerType.SCHEDULED);
    }

    /**
     * Verifies invalid trigger types fall back to manual.
     */
    @Test
    void manualWhenInvalidReturnsManualForInvalidTriggerType() {
        assertThat(TriggerTypeSanitizer.manualWhenInvalid("BROKEN"))
                .isEqualTo(TriggerType.MANUAL);
    }

    /**
     * Verifies missing trigger types fall back to manual.
     */
    @Test
    void manualWhenInvalidReturnsManualForMissingTriggerType() {
        assertThat(TriggerTypeSanitizer.manualWhenInvalid(null)).isEqualTo(TriggerType.MANUAL);
        assertThat(TriggerTypeSanitizer.manualWhenInvalid(" ")).isEqualTo(TriggerType.MANUAL);
    }
}
