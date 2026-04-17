package com.suda.ragassistant.knowledge.controller;

import com.suda.ragassistant.common.api.ApiResponse;
import com.suda.ragassistant.common.web.RequestIdHolder;
import com.suda.ragassistant.knowledge.dto.DocumentDetailResponse;
import com.suda.ragassistant.knowledge.dto.DocumentUploadResponse;
import com.suda.ragassistant.knowledge.service.KnowledgeBaseService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/kb")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @Operation(summary = "上传知识库文档")
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<DocumentUploadResponse> upload(
            @RequestParam(value = "kbId", defaultValue = "default") String kbId,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.success(knowledgeBaseService.upload(kbId, file), RequestIdHolder.get());
    }

    @Operation(summary = "查询文档解析与索引状态")
    @GetMapping("/documents/{documentId}")
    public ApiResponse<DocumentDetailResponse> detail(@PathVariable @NotBlank String documentId) {
        return ApiResponse.success(knowledgeBaseService.detail(documentId), RequestIdHolder.get());
    }
}
