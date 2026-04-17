package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.knowledge.domain.KbDocumentEntity;
import com.suda.ragassistant.knowledge.dto.DocumentUploadResponse;
import com.suda.ragassistant.knowledge.repository.KbChunkRepository;
import com.suda.ragassistant.knowledge.repository.KbDocumentRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class KnowledgeBaseServiceTest {

    @Test
    void shouldTriggerAsyncIngestionOnlyAfterCommit() throws Exception {
        KbDocumentRepository documentRepository = Mockito.mock(KbDocumentRepository.class);
        KbChunkRepository chunkRepository = Mockito.mock(KbChunkRepository.class);
        DocumentStorageService documentStorageService = Mockito.mock(DocumentStorageService.class);
        KnowledgeAsyncIngestionService knowledgeAsyncIngestionService = Mockito.mock(KnowledgeAsyncIngestionService.class);
        KnowledgeBaseService knowledgeBaseService = new KnowledgeBaseService(
                documentRepository,
                chunkRepository,
                documentStorageService,
                knowledgeAsyncIngestionService);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "demo-kb.md",
                "text/markdown",
                "RAG knowledge base demo".getBytes(StandardCharsets.UTF_8));
        Mockito.when(documentStorageService.store(
                        ArgumentMatchers.anyString(),
                        ArgumentMatchers.any()))
                .thenReturn("storage/demo-kb.md");
        Mockito.when(documentRepository.save(ArgumentMatchers.any(KbDocumentEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSynchronizationManager.initSynchronization();
        try {
            DocumentUploadResponse response = knowledgeBaseService.upload("default", file);

            Mockito.verify(knowledgeAsyncIngestionService, Mockito.never()).ingest(ArgumentMatchers.anyString());

            List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
            Assertions.assertEquals(1, synchronizations.size());

            synchronizations.forEach(TransactionSynchronization::afterCommit);

            Mockito.verify(knowledgeAsyncIngestionService).ingest(response.documentId());
        }
        finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
