package com.stratosphere.api.wrapper;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Canonical response envelope for every JSON endpoint.
 *
 * <p>Shape (intentionally stable — bumping it is a v2 concern):
 * <pre>
 * {
 *   "success": true,
 *   "message": "User created successfully",
 *   "data":    { ... },
 *   "error":   null,
 *   "timestamp": "2026-01-01T00:00:00Z"
 * }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        ApiError error,
        Instant timestamp
) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "OK", data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, message, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(false, message, null, new ApiError(code, message, null), Instant.now());
    }

    public static <T> ApiResponse<T> error(String code, String message, Object details) {
        return new ApiResponse<>(false, message, null, new ApiError(code, message, details), Instant.now());
    }

    public record ApiError(String code, String message, Object details) {}
}
