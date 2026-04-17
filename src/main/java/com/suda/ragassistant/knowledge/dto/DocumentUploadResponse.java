package com.suda.ragassistant.knowledge.dto;

import com.suda.ragassistant.knowledge.domain.DocumentStatus;
import java.time.LocalDateTime;

public record DocumentUploadResponse(
        String documentId,
        String kbId,
        String filename,
        DocumentStatus status,
        LocalDateTime createdAt
) {
}
