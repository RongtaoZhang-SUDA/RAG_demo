package com.suda.ragassistant.chat.model;

import com.suda.ragassistant.chat.dto.ReferenceResponse;
import java.util.List;

public record ChatResult(
        String sessionId,
        String kbId,
        String question,
        String answer,
        FallbackType fallbackType,
        int topK,
        int hitCount,
        long latencyMs,
        List<ReferenceResponse> references
) {
}
