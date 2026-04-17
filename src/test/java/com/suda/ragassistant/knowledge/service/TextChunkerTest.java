package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.common.config.StorageProperties;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

    @Test
    void shouldSplitTextWithOverlap() {
        StorageProperties properties = new StorageProperties();
        properties.setChunkSize(10);
        properties.setChunkOverlap(2);
        TextChunker textChunker = new TextChunker(properties);

        List<TextChunk> chunks = textChunker.split("0123456789ABCDEFGHIJ");

        Assertions.assertEquals(3, chunks.size());
        Assertions.assertEquals("0123456789", chunks.get(0).content());
        Assertions.assertEquals("89ABCDEFGH", chunks.get(1).content());
        Assertions.assertEquals("GHIJ", chunks.get(2).content());
        Assertions.assertEquals(8, chunks.get(1).charStart());
    }

    @Test
    void shouldRejectInvalidChunkWindow() {
        StorageProperties properties = new StorageProperties();
        TextChunker textChunker = new TextChunker(properties);

        Assertions.assertThrows(IllegalArgumentException.class, () -> textChunker.split("abc", 10, 10));
    }
}
