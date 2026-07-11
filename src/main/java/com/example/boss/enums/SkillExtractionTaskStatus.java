package com.example.boss.enums;

/**
 * Status values for skill extraction tasks.
 */
public enum SkillExtractionTaskStatus {

    /**
     * Task is created but not running.
     */
    PENDING,

    /**
     * Task is calling the LLM.
     */
    RUNNING,

    /**
     * Task completed and wrote extracted skills.
     */
    SUCCESS,

    /**
     * Task failed and wrote an error message.
     */
    FAILED
}
