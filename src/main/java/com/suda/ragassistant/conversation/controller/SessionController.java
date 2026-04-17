package com.suda.ragassistant.conversation.controller;

import com.suda.ragassistant.common.api.ApiResponse;
import com.suda.ragassistant.common.web.RequestIdHolder;
import com.suda.ragassistant.conversation.dto.ConversationMessageResponse;
import com.suda.ragassistant.conversation.dto.CreateSessionRequest;
import com.suda.ragassistant.conversation.dto.SessionResponse;
import com.suda.ragassistant.conversation.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final ConversationService conversationService;

    public SessionController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @Operation(summary = "创建会话")
    @PostMapping
    public ApiResponse<SessionResponse> create(@RequestBody(required = false) CreateSessionRequest request) {
        CreateSessionRequest actualRequest = request == null ? new CreateSessionRequest("default", "新建会话") : request;
        return ApiResponse.success(conversationService.createSession(actualRequest), RequestIdHolder.get());
    }

    @Operation(summary = "查询会话历史消息")
    @GetMapping("/{sessionId}/messages")
    public ApiResponse<List<ConversationMessageResponse>> listMessages(@PathVariable @NotBlank String sessionId) {
        return ApiResponse.success(conversationService.listMessages(sessionId), RequestIdHolder.get());
    }
}
