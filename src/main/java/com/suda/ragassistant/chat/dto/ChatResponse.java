package com.suda.ragassistant.chat.dto;

import java.util.List;

public record ChatResponse(
        String sessionId,
        String kbId,
        String question,
        String answer,
        String fallbackType,
        int topK,
        int hitCount,
        long latencyMs,
        List<ReferenceResponse> references
) {
}
