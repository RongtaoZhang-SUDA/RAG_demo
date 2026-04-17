package com.suda.ragassistant.knowledge.service;

import com.suda.ragassistant.common.api.ErrorCode;
import com.suda.ragassistant.common.exception.BusinessException;
import com.suda.ragassistant.common.util.IdGenerator;
import com.suda.ragassistant.knowledge.domain.DocumentStatus;
import com.suda.ragassistant.knowledge.domain.KbDocumentEntity;
import com.suda.ragassistant.knowledge.dto.DocumentDetailResponse;
import com.suda.ragassistant.knowledge.dto.DocumentUploadResponse;
import com.suda.ragassistant.knowledge.repository.KbChunkRepository;
import com.suda.ragassistant.knowledge.repository.KbDocumentRepository;
import java.io.IOException;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KnowledgeBaseService {

    private final KbDocumentRepository documentRepository;
    private final KbChunkRepository chunkRepository;
    private final DocumentStorageService storageService;
    private final KnowledgeAsyncIngestionService asyncIngestionService;

    public KnowledgeBaseService(
            KbDocumentRepository documentRepository,
            KbChunkRepository chunkRepository,
            DocumentStorageService storageService,
            KnowledgeAsyncIngestionService asyncIngestionService
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.storageService = storageService;
        this.asyncIngestionService = asyncIngestionService;
    }

    @Transactional
    public DocumentUploadResponse upload(String kbId, MultipartFile file) {
        validateFile(file);
        String documentId = IdGenerator.shortUuid();
        String storedPath;
        try {
            storedPath = storageService.store(documentId, file);
        }
        catch (IOException exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        KbDocumentEntity entity = new KbDocumentEntity();
        entity.setId(documentId);
        entity.setKbId(StringUtils.hasText(kbId) ? kbId.trim() : "default");
        entity.setOriginalFilename(file.getOriginalFilename());
        entity.setStoredPath(storedPath);
        entity.setContentType(file.getContentType());
        entity.setFileSize(file.getSize());
        entity.setStatus(DocumentStatus.UPLOADED);
        entity.setChunkCount(0);
        documentRepository.save(entity);

        triggerIngestionAfterCommit(documentId);
        return new DocumentUploadResponse(entity.getId(), entity.getKbId(), entity.getOriginalFilename(), entity.getStatus(), entity.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public DocumentDetailResponse detail(String documentId) {
        KbDocumentEntity entity = documentRepository.findById(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND, "文档不存在", HttpStatus.NOT_FOUND));
        int chunkCount = (int) chunkRepository.countByDocumentId(documentId);
        return new DocumentDetailResponse(
                entity.getId(),
                entity.getKbId(),
                entity.getOriginalFilename(),
                entity.getStatus(),
                chunkCount,
                entity.getErrorMessage(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_PARAM, "上传文件不能为空");
        }
        String filename = file.getOriginalFilename();
        String extension = filename != null && filename.contains(".")
                ? filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!java.util.List.of("pdf", "docx", "md", "txt").contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_UNSUPPORTED, "仅支持 pdf、docx、md、txt 文件");
        }
    }
    private void triggerIngestionAfterCommit(String documentId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            asyncIngestionService.ingest(documentId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                asyncIngestionService.ingest(documentId);
            }
        });
    }
}
