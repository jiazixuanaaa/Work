package com.example.boss.handler;

import com.example.boss.enums.ErrorCode;

/**
 * Business exception carrying a stable API error code.
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * Creates a business exception.
     *
     * @param errorCode stable error code
     * @param message user-readable message
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * Returns the stable error code.
     *
     * @return error code
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
