package com.example.boss.client;

import com.example.boss.domain.ExtractedSkill;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.SkillCategory;
import com.example.boss.handler.BusinessException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Parses extracted LLM skill JSON into domain objects with tolerant item-level handling.
 */
@Component
public class LlmSkillExtractionResponseParser {

    private final ObjectMapper objectMapper;

    /**
     * Creates the LLM skill extraction response parser.
     *
     * @param objectMapper JSON mapper
     */
    public LlmSkillExtractionResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses one structured skill extraction JSON payload.
     *
     * @param skillExtractionJson JSON object containing a top-level skills array
     * @return parsed skill extraction result
     */
    public SkillExtractionResult parse(String skillExtractionJson) {
        try {
            JsonNode root = objectMapper.readTree(skillExtractionJson);
            JsonNode skillsNode = root.path("skills");
            if (!skillsNode.isArray()) {
                throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 响应缺少 skills 数组");
            }
            return SkillExtractionResult.builder()
                    .summary(root.path("summary").asText(""))
                    .skills(parseSkills(skillsNode))
                    .build();
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 响应 JSON 解析失败");
        }
    }

    /**
     * Parses skill items. Invalid categories are kept as null so the persistence sanitizer can skip them.
     *
     * @param skillsNode skills array node
     * @return parsed skill items
     */
    private List<ExtractedSkill> parseSkills(JsonNode skillsNode) {
        List<ExtractedSkill> skills = new ArrayList<>();
        for (JsonNode skillNode : skillsNode) {
            skills.add(ExtractedSkill.builder()
                    .name(skillNode.path("name").asText(""))
                    .category(parseCategory(skillNode.path("category").asText("")))
                    .confidence(parseConfidence(skillNode.path("confidence").asText("")))
                    .evidence(skillNode.path("evidence").asText(""))
                    .build());
        }
        return skills;
    }

    private SkillCategory parseCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return null;
        }
        try {
            return SkillCategory.valueOf(category.trim().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private BigDecimal parseConfidence(String confidence) {
        if (!StringUtils.hasText(confidence)) {
            return null;
        }
        try {
            return new BigDecimal(confidence.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
