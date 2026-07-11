package com.example.boss.dto;

import com.example.boss.enums.ErrorCode;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Uniform API response wrapper used by all controllers.
 *
 * @param <T> response data type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ApiResponse<T> {

    private String code;

    private String message;

    private T data;

    /**
     * Builds a successful response.
     *
     * @param data response data
     * @param <T> response data type
     * @return success response
     */
    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .code("SUCCESS")
                .message("ok")
                .data(data)
                .build();
    }

    /**
     * Builds an error response.
     *
     * @param errorCode stable error code
     * @param message user-readable message
     * @return error response
     */
    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return ApiResponse.<Void>builder()
                .code(errorCode.name())
                .message(message)
                .build();
    }
}
