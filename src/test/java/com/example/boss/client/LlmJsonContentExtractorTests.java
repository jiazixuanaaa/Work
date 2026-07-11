package com.example.boss.client;

import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for extracting structured JSON from LLM message content.
 */
class LlmJsonContentExtractorTests {

    private final LlmJsonContentExtractor extractor = new LlmJsonContentExtractor(new ObjectMapper());

    /**
     * Verifies plain JSON responses are accepted unchanged.
     */
    @Test
    void extractsPlainJsonObject() {
        String json = "{\"skills\":[],\"summary\":\"empty\"}";

        String extractedJson = extractor.extractSkillExtractionJson(json);

        assertThat(extractedJson).isEqualTo(json);
    }

    /**
     * Verifies fenced Markdown JSON responses are accepted.
     */
    @Test
    void extractsMarkdownFencedJsonObject() {
        String content = """
                ```json
                {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"required"}],"summary":"ok"}
                ```
                """;

        String extractedJson = extractor.extractSkillExtractionJson(content);

        assertThat(extractedJson)
                .startsWith("{\"skills\"")
                .contains("\"Spring Boot\"");
    }

    /**
     * Verifies JSON can be recovered when the model adds explanatory text around it.
     */
    @Test
    void extractsJsonObjectSurroundedByText() {
        String content = """
                Here is the extraction result:
                {"skills":[{"name":"MySQL","category":"database","confidence":0.88,"evidence":"MySQL"}],"summary":"ok"}
                Please review.
                """;

        String extractedJson = extractor.extractSkillExtractionJson(content);

        assertThat(extractedJson)
                .startsWith("{\"skills\"")
                .contains("\"MySQL\"");
    }

    /**
     * Verifies braces inside quoted JSON strings do not break object boundary detection.
     */
    @Test
    void keepsBracesInsideQuotedEvidence() {
        String content = """
                {"skills":[{"name":"Redis","category":"middleware","confidence":0.77,"evidence":"uses {redis} cache"}],"summary":"ok"}
                """;

        String extractedJson = extractor.extractSkillExtractionJson(content);

        assertThat(extractedJson)
                .contains("\"Redis\"")
                .contains("uses {redis} cache");
    }

    /**
     * Verifies invalid objects are skipped until a valid skill extraction payload is found.
     */
    @Test
    void skipsNonSkillJsonObjectsBeforeValidPayload() {
        String content = """
                {"note":"not the extraction payload"}
                {"skills":[{"name":"Kafka","category":"middleware","confidence":0.81,"evidence":"Kafka"}],"summary":"ok"}
                """;

        String extractedJson = extractor.extractSkillExtractionJson(content);

        assertThat(extractedJson)
                .startsWith("{\"skills\"")
                .contains("\"Kafka\"");
    }

    /**
     * Verifies responses without a top-level skills array are rejected.
     */
    @Test
    void rejectsJsonWithoutSkillsArray() {
        assertThatThrownBy(() -> extractor.extractSkillExtractionJson("{\"summary\":\"missing skills\"}"))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ErrorCode.LLM_CALL_FAILED));
    }

    /**
     * Verifies blank LLM content is rejected.
     */
    @Test
    void rejectsBlankContent() {
        assertThatThrownBy(() -> extractor.extractSkillExtractionJson("  "))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> assertThat(((BusinessException) exception).getErrorCode())
                        .isEqualTo(ErrorCode.LLM_CALL_FAILED));
    }
}
