package com.example.boss.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.StringUtils;

/**
 * Sanitizes LLM skill extraction output before persistence.
 */
public final class SkillExtractionResultSanitizer {

    private static final int MAX_SKILL_NAME_LENGTH = 100;

    private static final int MAX_NORMALIZED_NAME_LENGTH = 100;

    private static final int MAX_EVIDENCE_LENGTH = 1000;

    private SkillExtractionResultSanitizer() {
    }

    /**
     * Converts a raw LLM result into valid, unique, database-safe skill rows.
     *
     * @param result raw LLM extraction result
     * @return sanitized skills ordered by their first occurrence
     */
    public static List<SanitizedExtractedSkill> sanitize(SkillExtractionResult result) {
        List<ExtractedSkill> extractedSkills = result == null || result.getSkills() == null
                ? List.of()
                : result.getSkills();
        Map<String, SanitizedExtractedSkill> uniqueSkills = new LinkedHashMap<>();
        for (ExtractedSkill skill : extractedSkills) {
            SanitizedExtractedSkill sanitizedSkill = sanitizeSkill(skill);
            if (sanitizedSkill != null) {
                uniqueSkills.putIfAbsent(sanitizedSkill.getNormalizedName(), sanitizedSkill);
            }
        }
        return List.copyOf(uniqueSkills.values());
    }

    /**
     * Normalizes a skill display name for matching and de-duplication.
     *
     * @param skillName display skill name
     * @return normalized skill name, or empty text when input is blank
     */
    public static String normalize(String skillName) {
        if (!StringUtils.hasText(skillName)) {
            return "";
        }
        return truncate(skillName.trim().toLowerCase().replaceAll("[\\s-]+", "_"), MAX_NORMALIZED_NAME_LENGTH);
    }

    private static SanitizedExtractedSkill sanitizeSkill(ExtractedSkill skill) {
        if (skill == null || !StringUtils.hasText(skill.getName()) || skill.getCategory() == null) {
            return null;
        }
        String normalizedName = normalize(skill.getName());
        if (!StringUtils.hasText(normalizedName)) {
            return null;
        }
        return SanitizedExtractedSkill.builder()
                .skillName(truncate(skill.getName().trim(), MAX_SKILL_NAME_LENGTH))
                .normalizedName(normalizedName)
                .category(skill.getCategory())
                .confidence(clampConfidence(skill.getConfidence()))
                .evidence(truncate(StringUtils.hasText(skill.getEvidence()) ? skill.getEvidence().trim() : "",
                        MAX_EVIDENCE_LENGTH))
                .build();
    }

    private static BigDecimal clampConfidence(BigDecimal confidence) {
        if (confidence == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal clamped = confidence.max(BigDecimal.ZERO).min(BigDecimal.ONE);
        return clamped.setScale(4, RoundingMode.HALF_UP);
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
