package com.example.boss.client;

import com.example.boss.config.LlmRuntimeProperties;
import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.SkillExtractionResult;
import com.example.boss.enums.LlmProtocol;
import com.example.boss.handler.BusinessException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the OpenAI-compatible LLM client retry and response parsing behavior.
 */
class OpenAiCompatibleLlmClientTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Verifies the client retries once after a failed HTTP response and then parses the successful response.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsRetriesOnceAfterHttpFailure() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        HttpServer server = startServer(exchange -> {
            if (requestCount.incrementAndGet() == 1) {
                writeResponse(exchange, 500, "");
                return;
            }
            writeResponse(exchange, 200, successResponseBody());
        });
        try {
            OpenAiCompatibleLlmClient client = clientFor(server);

            SkillExtractionResult result = client.extractSkills(input());

            assertThat(requestCount).hasValue(2);
            assertThat(result.getSkills()).hasSize(1);
            assertThat(result.getSkills().get(0).getName()).isEqualTo("Spring Boot");
            assertThat(result.getSkills().get(0).getCategory().name()).isEqualTo("backend");
        } finally {
            server.stop(0);
        }
    }

    /**
     * Verifies the client stops after the configured initial call plus one retry.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsFailsAfterOneRetry() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        HttpServer server = startServer(exchange -> {
            requestCount.incrementAndGet();
            writeResponse(exchange, 500, "");
        });
        try {
            OpenAiCompatibleLlmClient client = clientFor(server);

            assertThatThrownBy(() -> client.extractSkills(input()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("LLM HTTP 调用失败");
            assertThat(requestCount).hasValue(2);
        } finally {
            server.stop(0);
        }
    }

    /**
     * Verifies the Ollama protocol uses the native chat endpoint without requiring an API key.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsSupportsOllamaProtocolWithoutApiKey() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            requestCount.incrementAndGet();
            assertThat(exchange.getRequestHeaders().containsKey("Authorization")).isFalse();
            writeResponse(exchange, 200, ollamaSuccessResponseBody());
        });
        server.start();
        try {
            LlmRuntimeProperties runtimeProperties = new LlmRuntimeProperties(
                    LlmProtocol.OLLAMA.name(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "",
                    "qwen2.5:7b");
            OpenAiCompatibleLlmClient client = clientFor(runtimeProperties);

            SkillExtractionResult result = client.extractSkills(input());

            assertThat(requestCount).hasValue(1);
            assertThat(client.provider()).isEqualTo("ollama");
            assertThat(result.getSkills()).hasSize(1);
            assertThat(result.getSkills().get(0).getName()).isEqualTo("Spring Boot");
        } finally {
            server.stop(0);
        }
    }

    /**
     * Verifies the Anthropic protocol uses the Messages API endpoint and API key header.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsSupportsAnthropicProtocol() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requestCount.incrementAndGet();
            assertThat(exchange.getRequestHeaders().getFirst("x-api-key")).isEqualTo("test-key");
            assertThat(exchange.getRequestHeaders().getFirst("anthropic-version")).isEqualTo("2023-06-01");
            writeResponse(exchange, 200, anthropicSuccessResponseBody());
        });
        server.start();
        try {
            LlmRuntimeProperties runtimeProperties = new LlmRuntimeProperties(
                    LlmProtocol.ANTHROPIC.name(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-key",
                    "claude-3-5-haiku-latest");
            OpenAiCompatibleLlmClient client = clientFor(runtimeProperties);

            SkillExtractionResult result = client.extractSkills(input());

            assertThat(requestCount).hasValue(1);
            assertThat(client.provider()).isEqualTo("anthropic");
            assertThat(result.getSkills()).hasSize(1);
        } finally {
            server.stop(0);
        }
    }

    /**
     * Verifies the Gemini protocol uses the generateContent endpoint and API key header.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsSupportsGeminiProtocol() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/gemini-1.5-flash:generateContent", exchange -> {
            requestCount.incrementAndGet();
            assertThat(exchange.getRequestHeaders().getFirst("x-goog-api-key")).isEqualTo("test-key");
            writeResponse(exchange, 200, geminiSuccessResponseBody());
        });
        server.start();
        try {
            LlmRuntimeProperties runtimeProperties = new LlmRuntimeProperties(
                    LlmProtocol.GEMINI.name(),
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-key",
                    "gemini-1.5-flash");
            OpenAiCompatibleLlmClient client = clientFor(runtimeProperties);

            SkillExtractionResult result = client.extractSkills(input());

            assertThat(requestCount).hasValue(1);
            assertThat(client.provider()).isEqualTo("gemini");
            assertThat(result.getSkills()).hasSize(1);
        } finally {
            server.stop(0);
        }
    }

    /**
     * Verifies an isolated draft call uses draft endpoint, key, and model without changing runtime values.
     *
     * @throws Exception when the local test server fails
     */
    @Test
    void extractSkillsUsesIsolatedDraftConfiguration() throws Exception {
        HttpServer server = startServer(exchange -> {
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer draft-key");
            assertThat(requestBody).contains("\"model\":\"draft-model\"");
            writeResponse(exchange, 200, successResponseBody());
        });
        try {
            LlmRuntimeProperties runtimeProperties = new LlmRuntimeProperties(
                    LlmProtocol.OPENAI_COMPATIBLE.name(),
                    "http://127.0.0.1:1",
                    "runtime-key",
                    "runtime-model");
            OpenAiCompatibleLlmClient client = clientFor(runtimeProperties);
            LlmCallConfiguration draftConfiguration = LlmCallConfiguration.builder()
                    .protocol(LlmProtocol.OPENAI_COMPATIBLE)
                    .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                    .apiKey("draft-key")
                    .model("draft-model")
                    .build();

            SkillExtractionResult result = client.extractSkills(input(), draftConfiguration);

            assertThat(result.getSkills()).hasSize(1);
            assertThat(client.model()).isEqualTo("runtime-model");
            assertThat(client.provider()).isEqualTo("openai-compatible");
        } finally {
            server.stop(0);
        }
    }

    private HttpServer startServer(HttpHandler handler) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", handler);
        server.start();
        return server;
    }

    private OpenAiCompatibleLlmClient clientFor(HttpServer server) {
        LlmRuntimeProperties runtimeProperties = new LlmRuntimeProperties(
                LlmProtocol.OPENAI_COMPATIBLE.name(),
                "http://127.0.0.1:" + server.getAddress().getPort(),
                "test-key",
                "test-model");
        return new OpenAiCompatibleLlmClient(
                runtimeProperties,
                objectMapper,
                new LlmJsonContentExtractor(objectMapper),
                new LlmSkillExtractionResponseParser(objectMapper));
    }

    private OpenAiCompatibleLlmClient clientFor(LlmRuntimeProperties runtimeProperties) {
        return new OpenAiCompatibleLlmClient(
                runtimeProperties,
                objectMapper,
                new LlmJsonContentExtractor(objectMapper),
                new LlmSkillExtractionResponseParser(objectMapper));
    }

    private LlmSkillExtractionInput input() {
        return LlmSkillExtractionInput.builder()
                .snapshotId(1L)
                .title("Java Backend Engineer")
                .companyName("Example Company")
                .city("Hangzhou")
                .salaryText("20-30K")
                .rawDescription("Spring Boot required")
                .directionName("Java Backend")
                .build();
    }

    private String successResponseBody() throws IOException {
        String content = """
                {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"Spring Boot required"}],"summary":"ok"}
                """;
        return objectMapper.writeValueAsString(Map.of(
                "choices",
                List.of(Map.of("message", Map.of("content", content)))));
    }

    private String ollamaSuccessResponseBody() throws IOException {
        String content = """
                {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"Spring Boot required"}],"summary":"ok"}
                """;
        return objectMapper.writeValueAsString(Map.of("message", Map.of("content", content)));
    }

    private String anthropicSuccessResponseBody() throws IOException {
        String content = """
                {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"Spring Boot required"}],"summary":"ok"}
                """;
        return objectMapper.writeValueAsString(Map.of("content", List.of(Map.of("text", content))));
    }

    private String geminiSuccessResponseBody() throws IOException {
        String content = """
                {"skills":[{"name":"Spring Boot","category":"backend","confidence":0.95,"evidence":"Spring Boot required"}],"summary":"ok"}
                """;
        return objectMapper.writeValueAsString(Map.of(
                "candidates",
                List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", content)))))));
    }

    private void writeResponse(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}
