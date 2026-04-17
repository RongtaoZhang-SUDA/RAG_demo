package com.suda.ragassistant.chat.dto;

public record ReferenceResponse(
        String chunkId,
        String documentId,
        String filename,
        int chunkIndex,
        String content,
        double score
) {
}
