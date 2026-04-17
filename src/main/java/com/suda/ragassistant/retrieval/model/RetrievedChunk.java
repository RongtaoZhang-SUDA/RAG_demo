package com.suda.ragassistant.retrieval.model;

public record RetrievedChunk(
        String chunkId,
        String documentId,
        String filename,
        int chunkIndex,
        String content,
        double score
) {
}
