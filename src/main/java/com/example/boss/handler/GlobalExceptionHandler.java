package com.example.boss.handler;

import com.example.boss.dto.ApiResponse;
import com.example.boss.enums.ErrorCode;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Converts server exceptions to the project-wide API response shape.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles explicit business failures.
     *
     * @param exception business exception
     * @return normalized error response
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleBusinessException(BusinessException exception) {
        return ApiResponse.error(exception.getErrorCode(), exception.getMessage());
    }

    /**
     * Handles bean validation failures on request bodies.
     *
     * @param exception validation exception
     * @return normalized error response
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED, message);
    }

    /**
     * Handles binding failures on model attributes and query parameters.
     *
     * @param exception binding exception
     * @return normalized error response
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleBindException(BindException exception) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED,
                message.isBlank() ? "请求参数绑定失败" : message);
    }

    /**
     * Handles validation failures on query parameters.
     *
     * @param exception validation exception
     * @return normalized error response
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleConstraintViolationException(ConstraintViolationException exception) {
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED, exception.getMessage());
    }

    /**
     * Handles path variable and simple parameter type mismatch failures.
     *
     * @param exception type mismatch exception
     * @return normalized error response
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) {
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED, exception.getName() + ": 参数类型错误");
    }

    /**
     * Handles missing or malformed JSON request bodies.
     *
     * @param exception unreadable HTTP message exception
     * @return normalized validation error response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleHttpMessageNotReadableException(HttpMessageNotReadableException exception) {
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED, "请求体不能为空或格式错误");
    }

    /**
     * Handles simple Spring response status exceptions.
     *
     * @param exception status exception
     * @return normalized error response
     */
    @ExceptionHandler(ResponseStatusException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleResponseStatusException(ResponseStatusException exception) {
        return ApiResponse.error(ErrorCode.INTERNAL_ERROR, exception.getReason());
    }

    /**
     * Handles unexpected server failures.
     *
     * @param exception unexpected exception
     * @return normalized error response
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> handleException(Exception exception) {
        LOGGER.error("Unexpected server exception", exception);
        return ApiResponse.error(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.defaultMessage());
    }
}
