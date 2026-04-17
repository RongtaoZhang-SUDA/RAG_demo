package com.suda.ragassistant.retrieval.service;

import com.suda.ragassistant.common.exception.ExternalServiceException;
import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SafeRetrievalService {

    private static final Logger log = LoggerFactory.getLogger(SafeRetrievalService.class);

    private final VectorStore vectorStore;

    public SafeRetrievalService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public RetrievalContext retrieve(String kbId, String question, int topK) {
        try {
            return search(kbId, question, topK, true);
        }
        catch (Exception exception) {
            if (StringUtils.hasText(kbId)) {
                log.warn("Filtered retrieval failed for kbId={}, fallback to unfiltered search", kbId, exception);
                try {
                    return search(kbId, question, topK, false);
                }
                catch (Exception fallbackException) {
                    log.error("Unfiltered retrieval also failed", fallbackException);
                    throw new ExternalServiceException("Redis 检索服务暂时不可用");
                }
            }
            throw new ExternalServiceException("Redis 检索服务暂时不可用");
        }
    }

    private RetrievalContext search(String kbId, String question, int topK, boolean withKbFilter) {
        SearchRequest.Builder builder = SearchRequest.builder()
                .query(question)
                .topK(topK)
                .similarityThreshold(0.0d);
        if (withKbFilter && StringUtils.hasText(kbId)) {
            builder.filterExpression("kbId == '" + escape(kbId.trim()) + "'");
        }
        List<Document> documents = vectorStore.similaritySearch(builder.build());
        List<RetrievedChunk> chunks = documents.stream()
                .map(this::toRetrievedChunk)
                .toList();
        return new RetrievalContext(kbId, chunks);
    }

    private RetrievedChunk toRetrievedChunk(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        return new RetrievedChunk(
                getString(metadata, "chunkId", document.getId()),
                getString(metadata, "documentId", ""),
                getString(metadata, "filename", "unknown"),
                getInt(metadata, "chunkIndex", 0),
                document.getText(),
                document.getScore() == null ? 0.0d : document.getScore());
    }

    private String getString(Map<String, Object> metadata, String key, String defaultValue) {
        Object value = metadata.get(key);
        return value == null ? defaultValue : value.toString();
    }

    private int getInt(Map<String, Object> metadata, String key, int defaultValue) {
        Object value = metadata.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString());
            }
            catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private String escape(String value) {
        return value.replace("'", "\\'");
    }
}
