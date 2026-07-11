package com.example.boss.client;

import com.example.boss.enums.ErrorCode;
import com.example.boss.handler.BusinessException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Extracts the structured JSON payload from LLM text responses.
 */
@Component
public class LlmJsonContentExtractor {

    private static final String CODE_FENCE = "```";

    private final ObjectMapper objectMapper;

    /**
     * Creates the JSON content extractor.
     *
     * @param objectMapper JSON mapper used to validate candidates
     */
    public LlmJsonContentExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Extracts the first valid skill extraction JSON object from LLM content.
     *
     * @param content raw LLM message content
     * @return JSON object string containing a top-level skills array
     */
    public String extractSkillExtractionJson(String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM response content is empty");
        }
        String trimmedContent = content.trim();
        List<String> candidates = new ArrayList<>();
        collectFencedJsonCandidates(trimmedContent, candidates);
        collectBalancedObjectCandidates(trimmedContent, candidates);
        return candidates.stream()
                .filter(this::hasSkillsArray)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LLM_CALL_FAILED,
                        "LLM response JSON parse failed"));
    }

    /**
     * Collects JSON object candidates from Markdown code fences.
     *
     * @param content raw LLM content
     * @param candidates destination candidate list
     */
    private void collectFencedJsonCandidates(String content, List<String> candidates) {
        int searchIndex = 0;
        while (searchIndex < content.length()) {
            int fenceStart = content.indexOf(CODE_FENCE, searchIndex);
            if (fenceStart < 0) {
                return;
            }
            int lineEnd = content.indexOf('\n', fenceStart + CODE_FENCE.length());
            if (lineEnd < 0) {
                return;
            }
            int fenceEnd = content.indexOf(CODE_FENCE, lineEnd + 1);
            if (fenceEnd < 0) {
                return;
            }
            String fencedBody = content.substring(lineEnd + 1, fenceEnd).trim();
            collectBalancedObjectCandidates(fencedBody, candidates);
            searchIndex = fenceEnd + CODE_FENCE.length();
        }
    }

    /**
     * Collects balanced JSON-like object candidates while respecting quoted strings.
     *
     * @param content content to scan
     * @param candidates destination candidate list
     */
    private void collectBalancedObjectCandidates(String content, List<String> candidates) {
        int objectStart = content.indexOf('{');
        while (objectStart >= 0) {
            int objectEnd = findBalancedObjectEnd(content, objectStart);
            if (objectEnd > objectStart) {
                candidates.add(content.substring(objectStart, objectEnd + 1).trim());
            }
            objectStart = content.indexOf('{', objectStart + 1);
        }
    }

    /**
     * Finds the end index of a balanced object starting at the supplied opening brace.
     *
     * @param content content to scan
     * @param objectStart opening brace index
     * @return closing brace index, or -1 when no balanced object exists
     */
    private int findBalancedObjectEnd(String content, int objectStart) {
        boolean inString = false;
        boolean escaped = false;
        int depth = 0;
        for (int index = objectStart; index < content.length(); index++) {
            char character = content.charAt(index);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    inString = false;
                }
                continue;
            }
            if (character == '"') {
                inString = true;
            } else if (character == '{') {
                depth++;
            } else if (character == '}') {
                depth--;
                if (depth == 0) {
                    return index;
                }
                if (depth < 0) {
                    return -1;
                }
            }
        }
        return -1;
    }

    /**
     * Checks whether a candidate is valid skill extraction JSON.
     *
     * @param candidate candidate JSON object
     * @return true when candidate has a top-level skills array
     */
    private boolean hasSkillsArray(String candidate) {
        try {
            JsonNode root = objectMapper.readTree(candidate);
            return root.path("skills").isArray();
        } catch (Exception exception) {
            return false;
        }
    }
}
