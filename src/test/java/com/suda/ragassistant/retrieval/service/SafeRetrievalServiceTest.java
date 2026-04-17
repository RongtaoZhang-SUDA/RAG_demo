package com.suda.ragassistant.retrieval.service;

import com.suda.ragassistant.retrieval.model.RetrievalContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

class SafeRetrievalServiceTest {

    @Test
    void shouldFallbackToUnfilteredSearchWhenKbFilterQueryFails() {
        VectorStore vectorStore = Mockito.mock(VectorStore.class);
        SafeRetrievalService retrievalService = new SafeRetrievalService(vectorStore);

        Mockito.doAnswer(invocation -> {
                    SearchRequest request = invocation.getArgument(0);
                    if (request.hasFilterExpression()) {
                        throw new RuntimeException("filter query failed");
                    }
                    return List.of(new Document(
                            "chunk-1",
                            "SSE stream events include meta, reference, delta and done.",
                            Map.of(
                                    "chunkId", "chunk-1",
                                    "documentId", "doc-1",
                                    "filename", "demo-kb.md",
                                    "chunkIndex", 0)));
                })
                .when(vectorStore)
                .similaritySearch(ArgumentMatchers.any(SearchRequest.class));

        RetrievalContext context = retrievalService.retrieve("default", "SSE", 5);

        Assertions.assertFalse(context.isEmpty());
        Assertions.assertEquals(1, context.references().size());
        Assertions.assertEquals("chunk-1", context.references().get(0).chunkId());
        Mockito.verify(vectorStore, Mockito.times(2)).similaritySearch(ArgumentMatchers.any(SearchRequest.class));
    }
}
