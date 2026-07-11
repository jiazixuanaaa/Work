package com.example.boss.collector;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses platform salary text into monthly RMB amounts for statistics.
 */
public final class SalaryParser {

    private static final Pattern RANGE_PATTERN = Pattern.compile(
            "(\\d+(?:\\.\\d+)?)\\s*([Kk]|千|万)?\\s*[-~—–]\\s*(\\d+(?:\\.\\d+)?)\\s*([Kk]|千|万)");

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private static final BigDecimal TEN_THOUSAND = BigDecimal.valueOf(10000);

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    /**
     * Prevents instantiation.
     */
    private SalaryParser() {
    }

    /**
     * Parses the minimum monthly salary amount.
     *
     * @param salaryText raw platform salary text
     * @return monthly RMB minimum, or null when the text cannot be parsed
     */
    public static BigDecimal parseMonthlyMin(String salaryText) {
        ParsedSalary parsedSalary = parseSalary(salaryText);
        return parsedSalary == null ? null : parsedSalary.min();
    }

    /**
     * Parses the maximum monthly salary amount.
     *
     * @param salaryText raw platform salary text
     * @return monthly RMB maximum, or null when the text cannot be parsed
     */
    public static BigDecimal parseMonthlyMax(String salaryText) {
        ParsedSalary parsedSalary = parseSalary(salaryText);
        return parsedSalary == null ? null : parsedSalary.max();
    }

    /**
     * Parses a full salary range and rejects invalid ranges.
     *
     * @param salaryText raw platform salary text
     * @return parsed salary range, or null when the range is invalid or unknown
     */
    private static ParsedSalary parseSalary(String salaryText) {
        Matcher matcher = matchRange(salaryText);
        if (matcher == null) {
            return null;
        }
        boolean annualSalary = isAnnualSalary(salaryText);
        BigDecimal min = parseAmount(matcher.group(1), matcher.group(2), matcher.group(4), annualSalary);
        BigDecimal max = parseAmount(matcher.group(3), matcher.group(4), matcher.group(4), annualSalary);
        if (min.compareTo(max) > 0) {
            return null;
        }
        return new ParsedSalary(min, max);
    }

    /**
     * Matches a salary range from raw text.
     *
     * @param salaryText raw platform salary text
     * @return matcher positioned at the range, or null when not parseable
     */
    private static Matcher matchRange(String salaryText) {
        if (salaryText == null || salaryText.trim().isEmpty()) {
            return null;
        }
        Matcher matcher = RANGE_PATTERN.matcher(salaryText.replace(",", ""));
        return matcher.find() ? matcher : null;
    }

    /**
     * Parses one salary number with its explicit or fallback unit.
     *
     * @param number numeric text
     * @param explicitUnit unit beside this number
     * @param fallbackUnit unit beside the other number
     * @param annualSalary whether the range is yearly
     * @return monthly RMB amount
     */
    private static BigDecimal parseAmount(String number,
                                          String explicitUnit,
                                          String fallbackUnit,
                                          boolean annualSalary) {
        BigDecimal amount = new BigDecimal(number).multiply(multiplier(explicitUnit == null ? fallbackUnit : explicitUnit));
        if (annualSalary) {
            return amount.divide(MONTHS_PER_YEAR, 2, RoundingMode.HALF_UP);
        }
        return amount;
    }

    /**
     * Returns the RMB multiplier for one supported salary unit.
     *
     * @param unit salary unit
     * @return RMB multiplier
     */
    private static BigDecimal multiplier(String unit) {
        if ("万".equals(unit)) {
            return TEN_THOUSAND;
        }
        return THOUSAND;
    }

    /**
     * Detects whether the salary text describes a yearly package.
     *
     * @param salaryText raw platform salary text
     * @return true when the salary is annual
     */
    private static boolean isAnnualSalary(String salaryText) {
        return salaryText != null && salaryText.contains("年");
    }

    /**
     * Parsed valid monthly salary range.
     *
     * @param min monthly RMB minimum
     * @param max monthly RMB maximum
     */
    private record ParsedSalary(BigDecimal min, BigDecimal max) {
    }
}
