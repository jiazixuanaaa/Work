package com.example.boss.enums;

/**
 * Stable API error codes returned to frontend callers.
 */
public enum ErrorCode {

    /**
     * Request parameters are invalid.
     */
    VALIDATION_FAILED("请求参数错误"),

    /**
     * Requested resource does not exist.
     */
    NOT_FOUND("资源不存在"),

    /**
     * Requested resource conflicts with an existing resource.
     */
    DUPLICATE_RESOURCE("资源重复"),

    /**
     * Collection task is waiting for manual processing.
     */
    COLLECTION_WAITING_MANUAL("采集等待人工处理"),

    /**
     * Recruiting platform access is limited.
     */
    PLATFORM_ACCESS_LIMITED("平台访问受限"),

    /**
     * LLM call failed.
     */
    LLM_CALL_FAILED("AI 调用失败"),

    /**
     * Unexpected server-side error.
     */
    INTERNAL_ERROR("服务端内部错误");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    /**
     * Returns the default user-readable message.
     *
     * @return default error message
     */
    public String defaultMessage() {
        return defaultMessage;
    }
}
