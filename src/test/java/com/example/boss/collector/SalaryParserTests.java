package com.example.boss.collector;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for platform salary text parsing.
 */
class SalaryParserTests {

    /**
     * Verifies standard K ranges are parsed as monthly RMB.
     */
    @Test
    void parsesKSalaryRange() {
        assertThat(SalaryParser.parseMonthlyMin("25-35K")).isEqualByComparingTo(BigDecimal.valueOf(25000));
        assertThat(SalaryParser.parseMonthlyMax("25-35K")).isEqualByComparingTo(BigDecimal.valueOf(35000));
    }

    /**
     * Verifies repeated K units and extra monthly salary count suffixes do not break parsing.
     */
    @Test
    void parsesKSalaryRangeWithBonusSuffix() {
        assertThat(SalaryParser.parseMonthlyMin("20K-30K·13薪")).isEqualByComparingTo(BigDecimal.valueOf(20000));
        assertThat(SalaryParser.parseMonthlyMax("20K-30K·13薪")).isEqualByComparingTo(BigDecimal.valueOf(30000));
    }

    /**
     * Verifies Chinese ten-thousand monthly ranges are parsed as monthly RMB.
     */
    @Test
    void parsesWanMonthlySalaryRange() {
        assertThat(SalaryParser.parseMonthlyMin("1.5-2万/月")).isEqualByComparingTo(BigDecimal.valueOf(15000));
        assertThat(SalaryParser.parseMonthlyMax("1.5-2万/月")).isEqualByComparingTo(BigDecimal.valueOf(20000));
    }

    /**
     * Verifies Chinese thousand monthly ranges are parsed as monthly RMB.
     */
    @Test
    void parsesThousandMonthlySalaryRange() {
        assertThat(SalaryParser.parseMonthlyMin("15千-20千/月")).isEqualByComparingTo(BigDecimal.valueOf(15000));
        assertThat(SalaryParser.parseMonthlyMax("15千-20千/月")).isEqualByComparingTo(BigDecimal.valueOf(20000));
    }

    /**
     * Verifies yearly ten-thousand ranges are converted to monthly RMB.
     */
    @Test
    void parsesAnnualWanSalaryRangeAsMonthlyAmount() {
        assertThat(SalaryParser.parseMonthlyMin("30-60万/年")).isEqualByComparingTo("25000.00");
        assertThat(SalaryParser.parseMonthlyMax("30-60万/年")).isEqualByComparingTo("50000.00");
    }

    /**
     * Verifies unstructured salary text remains unknown instead of producing fake salary amounts.
     */
    @Test
    void returnsNullForUnparseableSalaryText() {
        assertThat(SalaryParser.parseMonthlyMin("面议")).isNull();
        assertThat(SalaryParser.parseMonthlyMax("面议")).isNull();
    }

    /**
     * Verifies reversed salary ranges are rejected instead of entering statistics.
     */
    @Test
    void returnsNullForReversedSalaryRange() {
        assertThat(SalaryParser.parseMonthlyMin("35-25K")).isNull();
        assertThat(SalaryParser.parseMonthlyMax("35-25K")).isNull();
    }
}
