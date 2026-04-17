package com.suda.ragassistant.conversation.dto;

import com.suda.ragassistant.conversation.domain.MessageRole;
import java.time.LocalDateTime;

public record ConversationMessageResponse(
        String messageId,
        MessageRole role,
        String content,
        String fallbackType,
        Long latencyMs,
        Integer hitCount,
        LocalDateTime createdAt
) {
}
