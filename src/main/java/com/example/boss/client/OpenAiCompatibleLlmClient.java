package com.example.boss.client;

import com.example.boss.config.LlmRuntimeProperties;
import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.enums.ErrorCode;
import com.example.boss.enums.LlmProtocol;
import com.example.boss.handler.BusinessException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Multi-protocol LLM chat client for skill extraction.
 */
@Component
public class OpenAiCompatibleLlmClient implements LlmClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);

    private static final int MAX_ATTEMPTS = 2;

    private final LlmRuntimeProperties llmRuntimeProperties;

    private final HttpClient httpClient;

    private final ObjectMapper objectMapper;

    private final LlmJsonContentExtractor jsonContentExtractor;

    private final LlmSkillExtractionResponseParser skillExtractionResponseParser;

    /**
     * Creates the multi-protocol LLM client.
     *
     * @param llmRuntimeProperties runtime LLM configuration holder
     * @param objectMapper JSON mapper
     * @param jsonContentExtractor LLM JSON content extractor
     * @param skillExtractionResponseParser LLM skill extraction response parser
     */
    public OpenAiCompatibleLlmClient(LlmRuntimeProperties llmRuntimeProperties,
                                     ObjectMapper objectMapper,
                                     LlmJsonContentExtractor jsonContentExtractor,
                                     LlmSkillExtractionResponseParser skillExtractionResponseParser) {
        this.llmRuntimeProperties = llmRuntimeProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.objectMapper = objectMapper;
        this.jsonContentExtractor = jsonContentExtractor;
        this.skillExtractionResponseParser = skillExtractionResponseParser;
    }

    @Override
    public SkillExtractionResult extractSkills(LlmSkillExtractionInput input) {
        return extractSkills(input, currentConfiguration());
    }

    @Override
    public SkillExtractionResult extractSkills(LlmSkillExtractionInput input, LlmCallConfiguration configuration) {
        assertConfigured(configuration);
        String baseUrl = baseUrl(configuration);
        LlmProtocol protocol = protocol(configuration);
        String requestBody = buildRequestBody(input, protocol, configuration);
        RuntimeException lastException = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpRequest request = buildHttpRequest(baseUrl, protocol, requestBody, configuration);
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM HTTP 调用失败: " + response.statusCode());
                }
                return parseResponse(response.body(), protocol);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 调用被中断");
            } catch (RuntimeException exception) {
                lastException = exception;
            } catch (Exception exception) {
                lastException = new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 调用失败");
            }
        }
        if (lastException instanceof BusinessException businessException) {
            throw businessException;
        }
        throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 调用失败");
    }

    @Override
    public String provider() {
        return protocol().providerCode();
    }

    @Override
    public String model() {
        return llmRuntimeProperties.getModel();
    }

    private HttpRequest buildHttpRequest(String baseUrl,
                                         LlmProtocol protocol,
                                         String requestBody,
                                         LlmCallConfiguration configuration) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + endpoint(protocol, configuration)))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody));
        if (protocol == LlmProtocol.OPENAI_COMPATIBLE) {
            builder.header("Authorization", "Bearer " + apiKey(configuration));
        } else if (protocol == LlmProtocol.ANTHROPIC) {
            builder.header("x-api-key", apiKey(configuration))
                    .header("anthropic-version", "2023-06-01");
        } else if (protocol == LlmProtocol.GEMINI) {
            builder.header("x-goog-api-key", apiKey(configuration));
        }
        return builder.build();
    }

    private String endpoint(LlmProtocol protocol, LlmCallConfiguration configuration) {
        if (protocol == LlmProtocol.OLLAMA) {
            return "/api/chat";
        }
        if (protocol == LlmProtocol.ANTHROPIC) {
            return "/v1/messages";
        }
        if (protocol == LlmProtocol.GEMINI) {
            return "/v1beta/" + geminiModelPath(configuration) + ":generateContent";
        }
        return "/chat/completions";
    }

    private String buildRequestBody(LlmSkillExtractionInput input,
                                    LlmProtocol protocol,
                                    LlmCallConfiguration configuration) {
        try {
            Map<String, Object> request;
            if (protocol == LlmProtocol.OLLAMA) {
                request = Map.of(
                        "model", model(configuration),
                        "stream", false,
                        "messages", messages(input));
            } else if (protocol == LlmProtocol.ANTHROPIC) {
                request = Map.of(
                        "model", model(configuration),
                        "max_tokens", 2048,
                        "temperature", 0,
                        "system", systemPrompt(),
                        "messages", List.of(Map.of(
                                "role", "user",
                                "content", userPrompt(input))));
            } else if (protocol == LlmProtocol.GEMINI) {
                request = Map.of(
                        "contents", List.of(Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", systemPrompt() + "\n" + userPrompt(input))))),
                        "generationConfig", Map.of("temperature", 0));
            } else {
                request = Map.of(
                        "model", model(configuration),
                        "temperature", 0,
                        "messages", messages(input));
            }
            return objectMapper.writeValueAsString(request);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 请求构造失败");
        }
    }

    private List<Map<String, String>> messages(LlmSkillExtractionInput input) {
        return List.of(
                Map.of(
                        "role", "system",
                        "content", systemPrompt()),
                Map.of(
                        "role", "user",
                        "content", userPrompt(input)));
    }

    private SkillExtractionResult parseResponse(String responseBody, LlmProtocol protocol) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String content = responseContent(root, protocol);
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 响应内容为空");
            }
            return skillExtractionResponseParser.parse(jsonContentExtractor.extractSkillExtractionJson(content));
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM 响应 JSON 解析失败");
        }
    }

    private String responseContent(JsonNode root, LlmProtocol protocol) {
        if (protocol == LlmProtocol.OLLAMA) {
            return root.path("message").path("content").asText();
        }
        if (protocol == LlmProtocol.ANTHROPIC) {
            return root.path("content").path(0).path("text").asText();
        }
        if (protocol == LlmProtocol.GEMINI) {
            return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        }
        return root.path("choices").path(0).path("message").path("content").asText();
    }

    private String systemPrompt() {
        return """
                你是招聘岗位技能提取助手。只返回 JSON，不返回 Markdown。
                JSON 格式必须为 {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"证据"}],"summary":"摘要"}。
                category 只能是 backend、database、middleware、cloud_native、ai、data、frontend、architecture、foundation、soft_skill。
                confidence 必须是 0 到 1 之间的小数。
                """;
    }

    private String userPrompt(LlmSkillExtractionInput input) {
        return """
                岗位标题：%s
                公司名称：%s
                城市：%s
                薪资：%s
                岗位方向：%s
                岗位描述：
                %s
                """.formatted(
                nullToEmpty(input.getTitle()),
                nullToEmpty(input.getCompanyName()),
                nullToEmpty(input.getCity()),
                nullToEmpty(input.getSalaryText()),
                nullToEmpty(input.getDirectionName()),
                nullToEmpty(input.getRawDescription()));
    }

    private void assertConfigured(LlmCallConfiguration configuration) {
        if (!StringUtils.hasText(baseUrl(configuration)) || !StringUtils.hasText(model(configuration))) {
            throw new BusinessException(ErrorCode.LLM_CALL_FAILED, "LLM_BASE_URL 或 LLM_MODEL 未配置");
        }
        if (protocol(configuration).requiresApiKey() && !StringUtils.hasText(apiKey(configuration))) {
            throw new BusinessException(
                    ErrorCode.LLM_CALL_FAILED,
                    protocol(configuration).providerCode() + " 协议需要配置 LLM_API_KEY");
        }
    }

    private LlmProtocol protocol() {
        return protocol(currentConfiguration());
    }

    private LlmProtocol protocol(LlmCallConfiguration configuration) {
        return configuration == null || configuration.getProtocol() == null
                ? LlmProtocol.OPENAI_COMPATIBLE
                : configuration.getProtocol();
    }

    private String baseUrl(LlmCallConfiguration configuration) {
        return trimTrailingSlash(configuration == null ? "" : configuration.getBaseUrl());
    }

    private String apiKey(LlmCallConfiguration configuration) {
        return configuration == null || configuration.getApiKey() == null ? "" : configuration.getApiKey();
    }

    private String model(LlmCallConfiguration configuration) {
        return configuration == null || configuration.getModel() == null ? "" : configuration.getModel();
    }

    private String geminiModelPath(LlmCallConfiguration configuration) {
        String rawModel = model(configuration).trim();
        String modelPath = rawModel.startsWith("models/") ? rawModel : "models/" + rawModel;
        return URLEncoder.encode(modelPath, StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
    }

    /**
     * Copies active mutable properties into an isolated configuration for one call.
     *
     * @return current call configuration snapshot
     */
    private LlmCallConfiguration currentConfiguration() {
        return LlmCallConfiguration.builder()
                .protocol(llmRuntimeProperties.getProtocol())
                .baseUrl(llmRuntimeProperties.getBaseUrl())
                .apiKey(llmRuntimeProperties.getApiKey())
                .model(llmRuntimeProperties.getModel())
                .build();
    }

    private String trimTrailingSlash(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
