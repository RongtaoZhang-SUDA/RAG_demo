package com.suda.ragassistant.common.api;

public record ApiResponse<T>(
        String code,
        String message,
        String requestId,
        T data
) {

    public static <T> ApiResponse<T> success(T data, String requestId) {
        return new ApiResponse<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), requestId, data);
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode, String message, String requestId, T data) {
        return new ApiResponse<>(errorCode.getCode(), message, requestId, data);
    }
}
