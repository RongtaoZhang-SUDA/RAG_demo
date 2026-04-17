package com.suda.ragassistant.infra.embedding;

import com.suda.ragassistant.common.config.EmbeddingProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class LocalHashEmbeddingModelTest {

    @Test
    void shouldGenerateDeterministicEmbeddingsWithConfiguredDimensions() {
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setLocalDimensions(192);
        LocalHashEmbeddingModel model = new LocalHashEmbeddingModel(embeddingProperties);

        float[] first = model.embed("RAG知识库支持流式问答");
        float[] second = model.embed("RAG知识库支持流式问答");

        Assertions.assertEquals(192, model.dimensions());
        Assertions.assertArrayEquals(first, second);
    }

    @Test
    void shouldKeepSimilarTextsCloserThanDifferentTexts() {
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        LocalHashEmbeddingModel model = new LocalHashEmbeddingModel(embeddingProperties);

        float[] base = model.embed("系统支持文档上传、切分和流式问答");
        float[] similar = model.embed("这个系统支持文档切分以及流式问答");
        float[] different = model.embed("今天天气很好，适合出去散步");

        Assertions.assertTrue(cosine(base, similar) > cosine(base, different));
    }

    private double cosine(float[] left, float[] right) {
        double dot = 0.0d;
        double leftNorm = 0.0d;
        double rightNorm = 0.0d;
        for (int i = 0; i < left.length; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }
}
