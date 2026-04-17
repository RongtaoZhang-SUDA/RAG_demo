package com.suda.ragassistant.conversation.dto;

import java.time.LocalDateTime;

public record SessionResponse(
        String sessionId,
        String kbId,
        String title,
        LocalDateTime createdAt
) {
}
