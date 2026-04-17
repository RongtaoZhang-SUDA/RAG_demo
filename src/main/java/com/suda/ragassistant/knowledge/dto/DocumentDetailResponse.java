package com.suda.ragassistant.knowledge.dto;

import com.suda.ragassistant.knowledge.domain.DocumentStatus;
import java.time.LocalDateTime;

public record DocumentDetailResponse(
        String documentId,
        String kbId,
        String filename,
        DocumentStatus status,
        int chunkCount,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
