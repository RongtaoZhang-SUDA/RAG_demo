package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.knowledge.domain.DocumentStatus;
import com.suda.ragassistant.knowledge.domain.KbChunkEntity;
import com.suda.ragassistant.knowledge.domain.KbDocumentEntity;
import com.suda.ragassistant.knowledge.repository.KbChunkRepository;
import com.suda.ragassistant.knowledge.repository.KbDocumentRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class KnowledgeAsyncIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeAsyncIngestionService.class);

    private final KbDocumentRepository documentRepository;
    private final KbChunkRepository chunkRepository;
    private final DocumentTextExtractorService textExtractorService;
    private final TextChunker textChunker;
    private final VectorIndexService vectorIndexService;

    public KnowledgeAsyncIngestionService(
            KbDocumentRepository documentRepository,
            KbChunkRepository chunkRepository,
            DocumentTextExtractorService textExtractorService,
            TextChunker textChunker,
            VectorIndexService vectorIndexService
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.textExtractorService = textExtractorService;
        this.textChunker = textChunker;
        this.vectorIndexService = vectorIndexService;
    }

    @Async("ragTaskExecutor")
    @Transactional
    public void ingest(String documentId) {
        KbDocumentEntity document = documentRepository.findById(documentId).orElse(null);
        if (document == null) {
            log.warn("Skip ingest because document {} is not visible yet", documentId);
            return;
        }

        try {
            document.setStatus(DocumentStatus.PARSING);
            document.setErrorMessage(null);
            documentRepository.save(document);

            String text = textExtractorService.extractText(document.getStoredPath());
            if (!StringUtils.hasText(text)) {
                throw new IllegalStateException("文档解析后内容为空");
            }

            List<KbChunkEntity> chunkEntities = textChunker.split(text).stream()
                    .map(chunk -> toEntity(document, chunk))
                    .toList();
            chunkRepository.deleteByDocumentId(documentId);
            chunkRepository.saveAll(chunkEntities);

            document.setStatus(DocumentStatus.CHUNKED);
            document.setChunkCount(chunkEntities.size());
            documentRepository.save(document);

            vectorIndexService.indexDocument(document, chunkEntities);

            document.setStatus(DocumentStatus.INDEXED);
            document.setChunkCount(chunkEntities.size());
            documentRepository.save(document);
            log.info("Document {} indexed successfully with {} chunks", documentId, chunkEntities.size());
        }
        catch (Exception exception) {
            log.error("Failed to ingest document {}", documentId, exception);
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(exception.getMessage());
            documentRepository.save(document);
        }
    }

    private KbChunkEntity toEntity(KbDocumentEntity document, TextChunk chunk) {
        KbChunkEntity entity = new KbChunkEntity();
        entity.setId(com.suda.ragassistant.common.util.IdGenerator.shortUuid());
        entity.setDocumentId(document.getId());
        entity.setKbId(document.getKbId());
        entity.setChunkIndex(chunk.chunkIndex());
        entity.setCharStartPos(chunk.charStart());
        entity.setCharEndPos(chunk.charEnd());
        entity.setContent(chunk.content());
        return entity;
    }
}
