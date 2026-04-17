package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.audit.service.ChatAuditService;
import com.suda.ragassistant.chat.dto.ChatRequest;
import com.suda.ragassistant.chat.dto.ChatResponse;
import com.suda.ragassistant.common.config.ChatProperties;
import com.suda.ragassistant.conversation.domain.ConversationSessionEntity;
import com.suda.ragassistant.conversation.service.ConversationService;
import com.suda.ragassistant.infra.cache.HotAnswerCacheService;
import com.suda.ragassistant.infra.llm.LlmChatService;
import com.suda.ragassistant.infra.ratelimit.RateLimitDecision;
import com.suda.ragassistant.infra.ratelimit.RateLimitMode;
import com.suda.ragassistant.infra.ratelimit.RateLimitService;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.service.SafeRetrievalService;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

class ChatApplicationServiceTest {

    @Test
    void shouldReturnRetrievalFallbackWhenNoChunkMatched() {
        ChatProperties chatProperties = new ChatProperties();
        ConversationService conversationService = Mockito.mock(ConversationService.class);
        SafeRetrievalService retrievalService = Mockito.mock(SafeRetrievalService.class);
        PromptBuilder promptBuilder = new PromptBuilder();
        LlmChatService llmChatService = Mockito.mock(LlmChatService.class);
        ReadableFallbackAnswerService fallbackAnswerService = new ReadableFallbackAnswerService();
        HotAnswerCacheService hotAnswerCacheService = Mockito.mock(HotAnswerCacheService.class);
        RateLimitService rateLimitService = Mockito.mock(RateLimitService.class);
        ChatAuditService chatAuditService = Mockito.mock(ChatAuditService.class);
        Executor executor = Runnable::run;
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.initialize();

        ConversationSessionEntity session = new ConversationSessionEntity();
        session.setId("session-1");
        session.setKbId("default");

        Mockito.when(conversationService.getOrCreateSession(Mockito.any(), Mockito.any())).thenReturn(session);
        Mockito.when(conversationService.recentMessages("session-1", chatProperties.getHistoryTurns())).thenReturn(List.of());
        Mockito.when(rateLimitService.evaluate(Mockito.anyString(), Mockito.anyString()))
                .thenReturn(new RateLimitDecision(RateLimitMode.NORMAL, 1));
        Mockito.when(retrievalService.retrieve("default", "什么是RAG?", 5))
                .thenReturn(new RetrievalContext("default", List.of()));
        Mockito.when(hotAnswerCacheService.get(Mockito.anyString())).thenReturn(Optional.empty());

        ChatApplicationService service = new ChatApplicationService(
                chatProperties,
                conversationService,
                retrievalService,
                promptBuilder,
                llmChatService,
                fallbackAnswerService,
                hotAnswerCacheService,
                rateLimitService,
                chatAuditService,
                executor,
                scheduler);

        ChatResponse response = service.answer(new ChatRequest("什么是RAG?", "session-1", "default", 5), "127.0.0.1", "req-1");

        Assertions.assertEquals("RETRIEVAL_EMPTY", response.fallbackType());
        Assertions.assertTrue(response.answer().contains("未检索到"));
        Mockito.verify(conversationService).saveUserMessage("session-1", "什么是RAG?");
        Mockito.verify(conversationService).saveAssistantMessage(
                Mockito.eq("session-1"),
                ArgumentMatchers.contains("未检索到"),
                Mockito.eq("RETRIEVAL_EMPTY"),
                Mockito.anyLong(),
                Mockito.eq(0));
    }

    @Test
    void shouldReturnReferenceSummaryWhenLlmUnavailable() {
        ChatProperties chatProperties = new ChatProperties();
        ConversationService conversationService = Mockito.mock(ConversationService.class);
        SafeRetrievalService retrievalService = Mockito.mock(SafeRetrievalService.class);
        PromptBuilder promptBuilder = new PromptBuilder();
        LlmChatService llmChatService = Mockito.mock(LlmChatService.class);
        ReadableFallbackAnswerService fallbackAnswerService = new ReadableFallbackAnswerService();
        HotAnswerCacheService hotAnswerCacheService = Mockito.mock(HotAnswerCacheService.class);
        RateLimitService rateLimitService = Mockito.mock(RateLimitService.class);
        ChatAuditService chatAuditService = Mockito.mock(ChatAuditService.class);
        Executor executor = Runnable::run;
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.initialize();

        ConversationSessionEntity session = new ConversationSessionEntity();
        session.setId("session-1");
        session.setKbId("default");

        Mockito.when(conversationService.getOrCreateSession(Mockito.any(), Mockito.any())).thenReturn(session);
        Mockito.when(conversationService.recentMessages("session-1", chatProperties.getHistoryTurns())).thenReturn(List.of());
        Mockito.when(rateLimitService.evaluate(Mockito.anyString(), Mockito.anyString()))
                .thenReturn(new RateLimitDecision(RateLimitMode.NORMAL, 1));
        Mockito.when(retrievalService.retrieve("default", "SSE有哪些事件类型？", 5))
                .thenReturn(new RetrievalContext("default", List.of(
                        new RetrievedChunk("c1", "d1", "demo-kb.md", 1, "SSE 接口会返回 meta、reference、delta、fallback、done、error 等事件。", 0.92))));
        Mockito.when(llmChatService.answer(Mockito.anyString(), Mockito.anyString()))
                .thenThrow(new RuntimeException("403 forbidden"));
        Mockito.when(hotAnswerCacheService.get(Mockito.anyString())).thenReturn(Optional.empty());

        ChatApplicationService service = new ChatApplicationService(
                chatProperties,
                conversationService,
                retrievalService,
                promptBuilder,
                llmChatService,
                fallbackAnswerService,
                hotAnswerCacheService,
                rateLimitService,
                chatAuditService,
                executor,
                scheduler);

        ChatResponse response = service.answer(
                new ChatRequest("SSE有哪些事件类型？", "session-1", "default", 5),
                "127.0.0.1",
                "req-2");

        Assertions.assertEquals("SERVICE_UNAVAILABLE", response.fallbackType());
        Assertions.assertEquals(1, response.hitCount());
        Assertions.assertTrue(response.answer().contains("meta"));
        Assertions.assertFalse(response.references().isEmpty());
    }
}
