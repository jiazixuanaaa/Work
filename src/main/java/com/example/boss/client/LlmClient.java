package com.example.boss.client;

import com.example.boss.domain.LlmCallConfiguration;
import com.example.boss.domain.LlmSkillExtractionInput;
import com.example.boss.domain.SkillExtractionResult;

/**
 * Client abstraction for extracting structured skills with an LLM.
 */
public interface LlmClient {

    /**
     * Extracts skills from one job snapshot input.
     *
     * @param input LLM input payload
     * @return structured skill extraction result
     */
    SkillExtractionResult extractSkills(LlmSkillExtractionInput input);

    /**
     * Extracts skills using one isolated call configuration without changing active runtime settings.
     *
     * @param input LLM input payload
     * @param configuration isolated call configuration
     * @return structured skill extraction result
     */
    SkillExtractionResult extractSkills(LlmSkillExtractionInput input, LlmCallConfiguration configuration);

    /**
     * Returns the provider name used in extraction task records.
     *
     * @return provider name
     */
    String provider();

    /**
     * Returns the model name used in extraction task records.
     *
     * @return model name
     */
    String model();
}
