package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.audit.service.ChatAuditService;
import com.suda.ragassistant.chat.dto.ChatRequest;
import com.suda.ragassistant.chat.dto.ChatResponse;
import com.suda.ragassistant.chat.dto.ReferenceResponse;
import com.suda.ragassistant.chat.dto.SseEventPayload;
import com.suda.ragassistant.chat.model.ChatResult;
import com.suda.ragassistant.chat.model.FallbackType;
import com.suda.ragassistant.common.api.ErrorCode;
import com.suda.ragassistant.common.config.ChatProperties;
import com.suda.ragassistant.common.exception.ExternalServiceException;
import com.suda.ragassistant.common.util.HashUtils;
import com.suda.ragassistant.conversation.domain.ConversationMessageEntity;
import com.suda.ragassistant.conversation.domain.ConversationSessionEntity;
import com.suda.ragassistant.conversation.service.ConversationService;
import com.suda.ragassistant.infra.cache.HotAnswerCacheService;
import com.suda.ragassistant.infra.llm.LlmChatService;
import com.suda.ragassistant.infra.ratelimit.RateLimitDecision;
import com.suda.ragassistant.infra.ratelimit.RateLimitService;
import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import com.suda.ragassistant.retrieval.service.SafeRetrievalService;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

@Service
public class ChatApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ChatApplicationService.class);

    private final ChatProperties chatProperties;
    private final ConversationService conversationService;
    private final SafeRetrievalService retrievalService;
    private final PromptBuilder promptBuilder;
    private final LlmChatService llmChatService;
    private final ReadableFallbackAnswerService fallbackAnswerService;
    private final HotAnswerCacheService hotAnswerCacheService;
    private final RateLimitService rateLimitService;
    private final ChatAuditService chatAuditService;
    private final Executor ragTaskExecutor;
    private final ThreadPoolTaskScheduler taskScheduler;

    public ChatApplicationService(
            ChatProperties chatProperties,
            ConversationService conversationService,
            SafeRetrievalService retrievalService,
            PromptBuilder promptBuilder,
            LlmChatService llmChatService,
            ReadableFallbackAnswerService fallbackAnswerService,
            HotAnswerCacheService hotAnswerCacheService,
            RateLimitService rateLimitService,
            ChatAuditService chatAuditService,
            @Qualifier("ragTaskExecutor") Executor ragTaskExecutor,
            @Qualifier("ragTaskScheduler") ThreadPoolTaskScheduler taskScheduler
    ) {
        this.chatProperties = chatProperties;
        this.conversationService = conversationService;
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.llmChatService = llmChatService;
        this.fallbackAnswerService = fallbackAnswerService;
        this.hotAnswerCacheService = hotAnswerCacheService;
        this.rateLimitService = rateLimitService;
        this.chatAuditService = chatAuditService;
        this.ragTaskExecutor = ragTaskExecutor;
        this.taskScheduler = taskScheduler;
    }

    public ChatResponse answer(ChatRequest request, String clientId, String requestId) {
        ChatResult result = answerInternal(request, clientId, requestId);
        return new ChatResponse(
                result.sessionId(),
                result.kbId(),
                result.question(),
                result.answer(),
                result.fallbackType().name(),
                result.topK(),
                result.hitCount(),
                result.latencyMs(),
                result.references());
    }

    public SseEmitter stream(ChatRequest request, String clientId, String requestId) {
        SseEmitter emitter = new SseEmitter(chatProperties.getSseTimeoutMs());
        CompletableFuture.runAsync(() -> streamInternal(request, clientId, requestId, emitter), ragTaskExecutor);
        return emitter;
    }

    private ChatResult answerInternal(ChatRequest request, String clientId, String requestId) {
        long start = System.currentTimeMillis();
        String kbId = normalizedKbId(request.kbId());
        ConversationSessionEntity session = conversationService.getOrCreateSession(request.sessionId(), kbId);
        RateLimitSnapshot rateLimitSnapshot = rateLimitSnapshot(clientId, session.getId(), request.topK());
        List<ConversationMessageEntity> history = conversationService.recentMessages(session.getId(), rateLimitSnapshot.historyTurns());
        conversationService.saveUserMessage(session.getId(), request.question().trim());

        if (rateLimitSnapshot.blocked()) {
            String answer = fallbackAnswerService.rateLimited();
            return finalizeResult(
                    requestId,
                    session.getId(),
                    kbId,
                    request.question().trim(),
                    answer,
                    FallbackType.RATE_LIMIT_BLOCKED,
                    rateLimitSnapshot.topK(),
                    List.of(),
                    start);
        }

        String cacheKey = cacheKey(kbId, request.question());
        RetrievalContext retrievalContext;
        try {
            retrievalContext = retrievalService.retrieve(kbId, request.question().trim(), rateLimitSnapshot.topK());
        }
        catch (ExternalServiceException exception) {
            return serviceUnavailableResult(
                    requestId,
                    session.getId(),
                    kbId,
                    request.question().trim(),
                    cacheKey,
                    rateLimitSnapshot.topK(),
                    List.of(),
                    fallbackAnswerService.serviceUnavailable(),
                    start);
        }

        if (retrievalContext.isEmpty()) {
            String answer = fallbackAnswerService.retrievalEmpty(request.question().trim());
            return finalizeResult(
                    requestId,
                    session.getId(),
                    kbId,
                    request.question().trim(),
                    answer,
                    FallbackType.RETRIEVAL_EMPTY,
                    rateLimitSnapshot.topK(),
                    toReferenceResponses(retrievalContext.references()),
                    start);
        }

        String systemPrompt = promptBuilder.buildSystemPrompt(retrievalContext, history);
        String userPrompt = promptBuilder.buildUserPrompt(request.question().trim());
        try {
            String answer = CompletableFuture.supplyAsync(() -> llmChatService.answer(systemPrompt, userPrompt), ragTaskExecutor)
                    .orTimeout(chatProperties.getFirstTokenTimeoutMs(), TimeUnit.MILLISECONDS)
                    .join();
            if (!StringUtils.hasText(answer)) {
                throw new ExternalServiceException("模型返回空结果");
            }
            hotAnswerCacheService.put(cacheKey, answer);
            FallbackType fallbackType = rateLimitSnapshot.degraded() ? FallbackType.RATE_LIMIT_DEGRADED : FallbackType.NONE;
            return finalizeResult(
                    requestId,
                    session.getId(),
                    kbId,
                    request.question().trim(),
                    answer,
                    fallbackType,
                    rateLimitSnapshot.topK(),
                    toReferenceResponses(retrievalContext.references()),
                    start);
        }
        catch (CompletionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof TimeoutException) {
                String answer = fallbackAnswerService.timeoutSummary(request.question().trim(), retrievalContext);
                return finalizeResult(
                        requestId,
                        session.getId(),
                        kbId,
                        request.question().trim(),
                        answer,
                        FallbackType.MODEL_TIMEOUT,
                        rateLimitSnapshot.topK(),
                        toReferenceResponses(retrievalContext.references()),
                        start);
            }
            log.warn("LLM call failed, fallback to cache or retrieval summary", cause);
            return serviceUnavailableResult(
                    requestId,
                    session.getId(),
                    kbId,
                    request.question().trim(),
                    cacheKey,
                    rateLimitSnapshot.topK(),
                    toReferenceResponses(retrievalContext.references()),
                    fallbackAnswerService.serviceUnavailableSummary(request.question().trim(), retrievalContext),
                    start);
        }
    }

    private void streamInternal(ChatRequest request, String clientId, String requestId, SseEmitter emitter) {
        long start = System.currentTimeMillis();
        String kbId = normalizedKbId(request.kbId());
        ConversationSessionEntity session = conversationService.getOrCreateSession(request.sessionId(), kbId);
        RateLimitSnapshot rateLimitSnapshot = rateLimitSnapshot(clientId, session.getId(), request.topK());
        List<ConversationMessageEntity> history = conversationService.recentMessages(session.getId(), rateLimitSnapshot.historyTurns());
        conversationService.saveUserMessage(session.getId(), request.question().trim());
        String cacheKey = cacheKey(kbId, request.question());

        try {
            sendEvent(
                    emitter,
                    "meta",
                    ErrorCode.SUCCESS.getCode(),
                    "stream-started",
                    requestId,
                    mapOf("sessionId", session.getId(), "kbId", kbId, "topK", rateLimitSnapshot.topK(), "degraded", rateLimitSnapshot.degraded()));

            if (rateLimitSnapshot.blocked()) {
                String answer = fallbackAnswerService.rateLimited();
                completeWithFallback(emitter, requestId, session.getId(), kbId, request.question().trim(), answer,
                        FallbackType.RATE_LIMIT_BLOCKED, rateLimitSnapshot.topK(), List.of(), start);
                return;
            }

            RetrievalContext retrievalContext;
            try {
                retrievalContext = retrievalService.retrieve(kbId, request.question().trim(), rateLimitSnapshot.topK());
            }
            catch (ExternalServiceException exception) {
                ChatResult result = serviceUnavailableResult(
                        requestId,
                        session.getId(),
                        kbId,
                        request.question().trim(),
                        cacheKey,
                        rateLimitSnapshot.topK(),
                        List.of(),
                        fallbackAnswerService.serviceUnavailable(),
                        start);
                emitResultAsStream(emitter, requestId, result);
                return;
            }

            sendEvent(emitter, "reference", ErrorCode.SUCCESS.getCode(), "retrieval-ready", requestId, toReferenceResponses(retrievalContext.references()));

            if (retrievalContext.isEmpty()) {
                String answer = fallbackAnswerService.retrievalEmpty(request.question().trim());
                completeWithFallback(emitter, requestId, session.getId(), kbId, request.question().trim(), answer,
                        FallbackType.RETRIEVAL_EMPTY, rateLimitSnapshot.topK(), List.of(), start);
                return;
            }

            String systemPrompt = promptBuilder.buildSystemPrompt(retrievalContext, history);
            String userPrompt = promptBuilder.buildUserPrompt(request.question().trim());
            AtomicReference<Disposable> subscriptionRef = new AtomicReference<>();
            AtomicBoolean completed = new AtomicBoolean(false);
            AtomicBoolean firstTokenReceived = new AtomicBoolean(false);
            StringBuilder answerBuilder = new StringBuilder();

            ScheduledFuture<?> timeoutFuture = taskScheduler.schedule(() -> {
                if (completed.compareAndSet(false, true) && !firstTokenReceived.get()) {
                    Disposable disposable = subscriptionRef.get();
                    if (disposable != null) {
                        disposable.dispose();
                    }
                    String answer = fallbackAnswerService.timeoutSummary(request.question().trim(), retrievalContext);
                    completeWithFallback(emitter, requestId, session.getId(), kbId, request.question().trim(), answer,
                            FallbackType.MODEL_TIMEOUT, rateLimitSnapshot.topK(), toReferenceResponses(retrievalContext.references()), start);
                }
            }, Instant.now().plusMillis(chatProperties.getFirstTokenTimeoutMs()));

            Disposable disposable = llmChatService.streamAnswer(systemPrompt, userPrompt)
                    .subscribe(
                            chunk -> handleChunk(emitter, requestId, chunk, timeoutFuture, firstTokenReceived, completed, answerBuilder),
                            error -> handleStreamError(emitter, requestId, completed, timeoutFuture,
                                    serviceUnavailableResult(
                                            requestId,
                                            session.getId(),
                                            kbId,
                                            request.question().trim(),
                                            cacheKey,
                                            rateLimitSnapshot.topK(),
                                            toReferenceResponses(retrievalContext.references()),
                                            fallbackAnswerService.serviceUnavailableSummary(request.question().trim(), retrievalContext),
                                            start)),
                            () -> handleStreamComplete(emitter, requestId, session.getId(), kbId, request.question().trim(), cacheKey,
                                    retrievalContext, rateLimitSnapshot, completed, timeoutFuture, answerBuilder, start));
            subscriptionRef.set(disposable);
        }
        catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private void handleChunk(
            SseEmitter emitter,
            String requestId,
            String chunk,
            ScheduledFuture<?> timeoutFuture,
            AtomicBoolean firstTokenReceived,
            AtomicBoolean completed,
            StringBuilder answerBuilder
    ) {
        if (!StringUtils.hasText(chunk) || completed.get()) {
            return;
        }
        if (firstTokenReceived.compareAndSet(false, true)) {
            timeoutFuture.cancel(false);
        }
        answerBuilder.append(chunk);
        try {
            sendEvent(emitter, "delta", ErrorCode.SUCCESS.getCode(), "token", requestId, mapOf("content", chunk));
        }
        catch (IOException exception) {
            completed.set(true);
            throw new RuntimeException(exception);
        }
    }

    private void handleStreamError(
            SseEmitter emitter,
            String requestId,
            AtomicBoolean completed,
            ScheduledFuture<?> timeoutFuture,
            ChatResult result
    ) {
        if (completed.compareAndSet(false, true)) {
            timeoutFuture.cancel(false);
            emitResultAsStream(emitter, requestId, result);
        }
    }

    private void handleStreamComplete(
            SseEmitter emitter,
            String requestId,
            String sessionId,
            String kbId,
            String question,
            String cacheKey,
            RetrievalContext retrievalContext,
            RateLimitSnapshot rateLimitSnapshot,
            AtomicBoolean completed,
            ScheduledFuture<?> timeoutFuture,
            StringBuilder answerBuilder,
            long start
    ) {
        if (!completed.compareAndSet(false, true)) {
            return;
        }
        timeoutFuture.cancel(false);
        String answer = answerBuilder.toString();
        if (!StringUtils.hasText(answer)) {
            answer = fallbackAnswerService.timeoutSummary(question, retrievalContext);
            completeWithFallback(emitter, requestId, sessionId, kbId, question, answer,
                    FallbackType.MODEL_TIMEOUT, rateLimitSnapshot.topK(), toReferenceResponses(retrievalContext.references()), start);
            return;
        }
        hotAnswerCacheService.put(cacheKey, answer);
        FallbackType fallbackType = rateLimitSnapshot.degraded() ? FallbackType.RATE_LIMIT_DEGRADED : FallbackType.NONE;
        ChatResult result = finalizeResult(
                requestId,
                sessionId,
                kbId,
                question,
                answer,
                fallbackType,
                rateLimitSnapshot.topK(),
                toReferenceResponses(retrievalContext.references()),
                start);
        try {
            sendEvent(emitter, "done", ErrorCode.SUCCESS.getCode(), "completed", requestId,
                    mapOf("sessionId", result.sessionId(), "answer", result.answer(), "fallbackType",
                            result.fallbackType().name(), "latencyMs", result.latencyMs(), "hitCount", result.hitCount()));
            emitter.complete();
        }
        catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private void emitResultAsStream(SseEmitter emitter, String requestId, ChatResult result) {
        try {
            if (result.references() != null && !result.references().isEmpty()) {
                sendEvent(emitter, "reference", ErrorCode.SUCCESS.getCode(), "retrieval-ready", requestId, result.references());
            }
            sendEvent(emitter, "fallback", ErrorCode.SUCCESS.getCode(), result.fallbackType().name(), requestId,
                    mapOf("fallbackType", result.fallbackType().name(), "answer", result.answer()));
            sendEvent(emitter, "done", ErrorCode.SUCCESS.getCode(), "completed", requestId,
                    mapOf("sessionId", result.sessionId(), "answer", result.answer(), "fallbackType",
                            result.fallbackType().name(), "latencyMs", result.latencyMs(), "hitCount", result.hitCount()));
            emitter.complete();
        }
        catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private void completeWithFallback(
            SseEmitter emitter,
            String requestId,
            String sessionId,
            String kbId,
            String question,
            String answer,
            FallbackType fallbackType,
            int topK,
            List<ReferenceResponse> references,
            long start
    ) {
        ChatResult result = finalizeResult(requestId, sessionId, kbId, question, answer, fallbackType, topK, references, start);
        emitResultAsStream(emitter, requestId, result);
    }

    private ChatResult finalizeResult(
            String requestId,
            String sessionId,
            String kbId,
            String question,
            String answer,
            FallbackType fallbackType,
            int topK,
            List<ReferenceResponse> references,
            long start
    ) {
        long latency = System.currentTimeMillis() - start;
        conversationService.saveAssistantMessage(sessionId, answer, fallbackType.name(), latency, references.size());
        chatAuditService.save(requestId, sessionId, kbId, question, true, fallbackType.name(), topK, references.size(), latency, answer);
        return new ChatResult(sessionId, kbId, question, answer, fallbackType, topK, references.size(), latency, references);
    }

    private ChatResult serviceUnavailableResult(
            String requestId,
            String sessionId,
            String kbId,
            String question,
            String cacheKey,
            int topK,
            List<ReferenceResponse> references,
            String fallbackAnswer,
            long start
    ) {
        Optional<String> cachedAnswer = hotAnswerCacheService.get(cacheKey);
        String answer = cachedAnswer.orElse(fallbackAnswer);
        return finalizeResult(requestId, sessionId, kbId, question, answer, FallbackType.SERVICE_UNAVAILABLE, topK, references, start);
    }

    private void sendEvent(
            SseEmitter emitter,
            String event,
            String code,
            String message,
            String requestId,
            Object data
    ) throws IOException {
        emitter.send(SseEmitter.event()
                .name(event)
                .data(new SseEventPayload<>(event, code, message, requestId, LocalDateTime.now(), data), MediaType.APPLICATION_JSON));
    }

    private String cacheKey(String kbId, String question) {
        return "hot-answer:" + HashUtils.sha256(kbId + "::" + question.trim());
    }

    private String normalizedKbId(String kbId) {
        return StringUtils.hasText(kbId) ? kbId.trim() : "default";
    }

    private RateLimitSnapshot rateLimitSnapshot(String clientId, String sessionId, Integer requestedTopK) {
        RateLimitDecision decision = rateLimitService.evaluate(clientId, sessionId);
        int normalizedTopK = requestedTopK == null ? chatProperties.getDefaultTopK() : Math.min(requestedTopK, chatProperties.getMaxTopK());
        int topK = decision.isDegraded() ? Math.min(normalizedTopK, 3) : normalizedTopK;
        int historyTurns = decision.isDegraded() ? 2 : chatProperties.getHistoryTurns();
        return new RateLimitSnapshot(decision.isBlocked(), decision.isDegraded(), topK, historyTurns);
    }

    private List<ReferenceResponse> toReferenceResponses(List<RetrievedChunk> references) {
        return references.stream()
                .map(chunk -> new ReferenceResponse(
                        chunk.chunkId(),
                        chunk.documentId(),
                        chunk.filename(),
                        chunk.chunkIndex(),
                        chunk.content(),
                        chunk.score()))
                .toList();
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < values.length; index += 2) {
            map.put(String.valueOf(values[index]), values[index + 1]);
        }
        return map;
    }

    private record RateLimitSnapshot(
            boolean blocked,
            boolean degraded,
            int topK,
            int historyTurns
    ) {
    }
}
