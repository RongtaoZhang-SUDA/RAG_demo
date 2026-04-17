package com.suda.ragassistant.chat.controller;

import com.suda.ragassistant.chat.dto.ChatRequest;
import com.suda.ragassistant.chat.dto.ChatResponse;
import com.suda.ragassistant.chat.service.ChatApplicationService;
import com.suda.ragassistant.common.api.ApiResponse;
import com.suda.ragassistant.common.web.ClientRequestUtils;
import com.suda.ragassistant.common.web.RequestIdHolder;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatApplicationService chatApplicationService;

    public ChatController(ChatApplicationService chatApplicationService) {
        this.chatApplicationService = chatApplicationService;
    }

    @Operation(summary = "非流式问答")
    @PostMapping
    public ApiResponse<ChatResponse> answer(@Valid @RequestBody ChatRequest request, HttpServletRequest httpServletRequest) {
        String requestId = RequestIdHolder.get();
        String clientId = ClientRequestUtils.resolveClientId(httpServletRequest);
        return ApiResponse.success(chatApplicationService.answer(request, clientId, requestId), requestId);
    }

    @Operation(summary = "SSE 流式问答")
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest request, HttpServletRequest httpServletRequest) {
        String requestId = RequestIdHolder.get();
        String clientId = ClientRequestUtils.resolveClientId(httpServletRequest);
        return chatApplicationService.stream(request, clientId, requestId);
    }
}
