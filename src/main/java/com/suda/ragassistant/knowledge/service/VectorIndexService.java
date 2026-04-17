package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.common.exception.ExternalServiceException;
import com.suda.ragassistant.knowledge.domain.KbChunkEntity;
import com.suda.ragassistant.knowledge.domain.KbDocumentEntity;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
public class VectorIndexService {

    private final VectorStore vectorStore;

    public VectorIndexService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void indexDocument(KbDocumentEntity document, List<KbChunkEntity> chunks) {
        try {
            List<Document> documents = chunks.stream()
                    .map(chunk -> new Document(
                            chunk.getId(),
                            chunk.getContent(),
                            Map.of(
                                    "kbId", document.getKbId(),
                                    "documentId", document.getId(),
                                    "chunkId", chunk.getId(),
                                    "chunkIndex", chunk.getChunkIndex(),
                                    "filename", document.getOriginalFilename())))
                    .toList();
            vectorStore.add(documents);
        }
        catch (Exception exception) {
            throw new ExternalServiceException("向量索引写入失败");
        }
    }
}
