package com.suda.ragassistant.chat.model;

public enum FallbackType {
    NONE,
    RETRIEVAL_EMPTY,
    MODEL_TIMEOUT,
    RATE_LIMIT_DEGRADED,
    RATE_LIMIT_BLOCKED,
    SERVICE_UNAVAILABLE
}
