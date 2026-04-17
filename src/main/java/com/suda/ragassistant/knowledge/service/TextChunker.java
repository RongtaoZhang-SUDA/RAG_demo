package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.common.config.StorageProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class TextChunker {

    private final StorageProperties storageProperties;

    public TextChunker(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    public List<TextChunk> split(String text) {
        return split(text, storageProperties.getChunkSize(), storageProperties.getChunkOverlap());
    }

    public List<TextChunk> split(String text, int chunkSize, int overlap) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        if (chunkSize <= overlap) {
            throw new IllegalArgumentException("chunkSize must be greater than overlap");
        }
        List<TextChunk> chunks = new ArrayList<>();
        int start = 0;
        int index = 0;
        int length = text.length();
        while (start < length) {
            int end = Math.min(start + chunkSize, length);
            String content = text.substring(start, end).trim();
            if (!content.isBlank()) {
                chunks.add(new TextChunk(index++, start, end, content));
            }
            if (end == length) {
                break;
            }
            start = Math.max(0, end - overlap);
        }
        return chunks;
    }
}
