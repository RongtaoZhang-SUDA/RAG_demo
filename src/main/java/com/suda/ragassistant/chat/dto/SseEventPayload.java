package com.suda.ragassistant.chat.dto;

import java.time.LocalDateTime;

public record SseEventPayload<T>(
        String event,
        String code,
        String message,
        String requestId,
        LocalDateTime timestamp,
        T data
) {
}
