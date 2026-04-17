package com.suda.ragassistant.common.api;

public enum ErrorCode {

    SUCCESS("0", "success"),
    INVALID_PARAM("A0400", "请求参数异常"),
    FILE_TYPE_UNSUPPORTED("A0401", "暂不支持该文件类型"),
    DOCUMENT_NOT_FOUND("A0404", "知识库文档不存在"),
    SESSION_NOT_FOUND("A0404", "会话不存在"),
    RATE_LIMITED("A0429", "请求过于频繁，请稍后重试"),
    RETRIEVAL_EMPTY("B1404", "未检索到足够相关的知识"),
    MODEL_TIMEOUT("B1504", "模型响应超时"),
    SERVICE_UNAVAILABLE("B1503", "下游服务暂时不可用"),
    INTERNAL_ERROR("C5000", "服务开小差了，请稍后再试");

    private final String code;
    private final String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
