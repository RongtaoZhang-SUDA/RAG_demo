package com.suda.ragassistant.knowledge.service;

public record TextChunk(
        int chunkIndex,
        int charStart,
        int charEnd,
        String content
) {
}
