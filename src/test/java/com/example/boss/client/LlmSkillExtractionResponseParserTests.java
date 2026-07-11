package com.example.boss.client;

import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.SkillCategory;
import com.example.boss.handler.BusinessException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for parsing LLM skill extraction JSON into domain objects.
 */
class LlmSkillExtractionResponseParserTests {

    private final LlmSkillExtractionResponseParser parser = new LlmSkillExtractionResponseParser(new ObjectMapper());

    /**
     * Verifies skill categories are parsed case-insensitively.
     */
    @Test
    void parsesCategoryCaseInsensitively() {
        SkillExtractionResult result = parser.parse("""
                {"skills":[{"name":"Spring Boot","category":"Backend","confidence":0.95,"evidence":"required"}],"summary":"ok"}
                """);

        assertThat(result.getSummary()).isEqualTo("ok");
        assertThat(result.getSkills()).hasSize(1);
        assertThat(result.getSkills().get(0).getCategory()).isEqualTo(SkillCategory.backend);
        assertThat(result.getSkills().get(0).getConfidence()).isEqualByComparingTo("0.95");
    }

    /**
     * Verifies invalid item fields do not fail the entire parsed response.
     */
    @Test
    void keepsInvalidItemFieldsNullableForSanitizer() {
        SkillExtractionResult result = parser.parse("""
                {"skills":[{"name":"Unknown","category":"后端","confidence":"high","evidence":"bad item"}],"summary":"partial"}
                """);

        assertThat(result.getSkills()).hasSize(1);
        assertThat(result.getSkills().get(0).getCategory()).isNull();
        assertThat(result.getSkills().get(0).getConfidence()).isNull();
    }

    /**
     * Verifies malformed JSON still fails the LLM extraction.
     */
    @Test
    void rejectsMalformedJson() {
        assertThatThrownBy(() -> parser.parse("{\"skills\":["))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ErrorCode.LLM_CALL_FAILED));
    }
}
