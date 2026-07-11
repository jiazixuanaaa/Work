package com.example.boss.config;

import com.example.boss.enums.LlmProtocol;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Mutable runtime holder for LLM client configuration.
 *
 * <p>Seeded from environment variables at startup and overridable at runtime from the admin console
 * so LLM changes take effect without a restart. Sensitive API keys are never returned by the
 * settings query API.</p>
 */
@Data
@Component
public class LlmRuntimeProperties {

    private LlmProtocol protocol;

    private String baseUrl;

    private String apiKey;

    private String model;

    /**
     * Seeds the holder from environment-backed application properties.
     *
     * @param protocol LLM protocol
     * @param baseUrl OpenAI-compatible base URL
     * @param apiKey API key from the environment
     * @param model model name
     */
    public LlmRuntimeProperties(@Value("${app.llm.protocol:OPENAI_COMPATIBLE}") String protocol,
                                @Value("${app.llm.base-url:}") String baseUrl,
                                @Value("${app.llm.api-key:}") String apiKey,
                                @Value("${app.llm.model:gpt-4.1-mini}") String model) {
        this.protocol = LlmProtocol.from(protocol, LlmProtocol.OPENAI_COMPATIBLE);
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }
}
