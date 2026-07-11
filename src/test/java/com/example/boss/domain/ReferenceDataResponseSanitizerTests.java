package com.example.boss.domain;

import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.enums.CityScope;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for reference data response sanitizing rules.
 */
class ReferenceDataResponseSanitizerTests {

    /**
     * Verifies dictionary rows require a stable identity before exposure.
     */
    @Test
    void dictionaryRowsRequireId() {
        JobPlatformEntity platform = new JobPlatformEntity();
        platform.setId(1L);
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(2L);

        assertThat(ReferenceDataResponseSanitizer.hasRequiredPlatformFields(platform)).isTrue();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredDirectionFields(direction)).isTrue();

        platform.setId(null);
        direction.setId(null);

        assertThat(ReferenceDataResponseSanitizer.hasRequiredPlatformFields(platform)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredDirectionFields(direction)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredPlatformFields(null)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredDirectionFields(null)).isFalse();
    }

    /**
     * Verifies search condition rows require identity, keyword, valid city scope, and update time.
     */
    @Test
    void searchConditionRequiredFieldsRejectInvalidRows() {
        assertThat(ReferenceDataResponseSanitizer.hasRequiredSearchConditionFields(validSearchCondition())).isTrue();

        SearchConditionEntity missingKeyword = validSearchCondition();
        missingKeyword.setKeyword(" ");
        SearchConditionEntity invalidCityScope = validSearchCondition();
        invalidCityScope.setCityScope("unknown");
        SearchConditionEntity missingUpdatedAt = validSearchCondition();
        missingUpdatedAt.setUpdatedAt(null);

        assertThat(ReferenceDataResponseSanitizer.hasRequiredSearchConditionFields(missingKeyword)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredSearchConditionFields(invalidCityScope)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredSearchConditionFields(missingUpdatedAt)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.hasRequiredSearchConditionFields(null)).isFalse();
    }

    /**
     * Verifies response helper methods keep public values inside contract-safe defaults.
     */
    @Test
    void helperMethodsReturnContractSafeValues() {
        assertThat(ReferenceDataResponseSanitizer.parseCityScope(" CITY ")).isEqualTo(CityScope.CITY);
        assertThat(ReferenceDataResponseSanitizer.parseCityScope("city")).isNull();
        assertThat(ReferenceDataResponseSanitizer.falseWhenNull(null)).isFalse();
        assertThat(ReferenceDataResponseSanitizer.falseWhenNull(Boolean.TRUE)).isTrue();
        assertThat(ReferenceDataResponseSanitizer.zeroWhenNull(null)).isZero();
        assertThat(ReferenceDataResponseSanitizer.zeroWhenNull(5)).isEqualTo(5);
        assertThat(ReferenceDataResponseSanitizer.textOrEmpty(" value ")).isEqualTo("value");
        assertThat(ReferenceDataResponseSanitizer.textOrEmpty(null)).isEmpty();
    }

    private SearchConditionEntity validSearchCondition() {
        SearchConditionEntity entity = new SearchConditionEntity();
        entity.setId(1L);
        entity.setDirectionId(2L);
        entity.setKeyword("Java");
        entity.setCityScope(CityScope.NATIONAL.name());
        entity.setUpdatedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }
}
