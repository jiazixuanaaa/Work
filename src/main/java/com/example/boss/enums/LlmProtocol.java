package com.example.boss.enums;

import java.util.Locale;
import org.springframework.util.StringUtils;

/**
 * Supported LLM wire protocols for skill extraction.
 */
public enum LlmProtocol {

    /**
     * OpenAI-compatible chat completions protocol.
     */
    OPENAI_COMPATIBLE,

    /**
     * Native Ollama local chat API protocol.
     */
    OLLAMA,

    /**
     * Anthropic Messages API protocol.
     */
    ANTHROPIC,

    /**
     * Google Gemini generateContent API protocol.
     */
    GEMINI;

    /**
     * Parses a stored or request protocol value with a fallback.
     *
     * @param value raw protocol value
     * @param fallback fallback protocol
     * @return parsed protocol or fallback
     */
    public static LlmProtocol from(String value, LlmProtocol fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return LlmProtocol.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }

    /**
     * Returns the stable provider code persisted in extraction task records.
     *
     * @return provider code
     */
    public String providerCode() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Returns whether this protocol requires a cloud API key.
     *
     * @return true when API key is required
     */
    public boolean requiresApiKey() {
        return this != OLLAMA;
    }
}
