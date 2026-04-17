package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ReadableFallbackAnswerServiceTest {

    private final ReadableFallbackAnswerService fallbackAnswerService = new ReadableFallbackAnswerService();

    @Test
    void shouldCreateRetrievalEmptyHint() {
        String answer = fallbackAnswerService.retrievalEmpty("如何实现SSE？");

        Assertions.assertTrue(answer.contains("未检索到"));
        Assertions.assertTrue(answer.contains("如何实现SSE？"));
    }

    @Test
    void shouldCreateTimeoutSummaryFromReferences() {
        RetrievalContext retrievalContext = new RetrievalContext("default", List.of(
                new RetrievedChunk("c1", "d1", "设计文档.md", 0, "系统使用 SSE 向前端推送流式结果。", 0.91),
                new RetrievedChunk("c2", "d1", "设计文档.md", 1, "缓存用于服务不可用时降级。", 0.82)));

        String answer = fallbackAnswerService.timeoutSummary("项目如何兜底？", retrievalContext);

        Assertions.assertTrue(answer.contains("摘要答案"));
        Assertions.assertTrue(answer.contains("设计文档.md"));
        Assertions.assertTrue(answer.contains("SSE"));
    }

    @Test
    void shouldCreateServiceUnavailableSummaryFromReferences() {
        RetrievalContext retrievalContext = new RetrievalContext("default", List.of(
                new RetrievedChunk("c1", "d1", "demo-kb.md", 2, "系统提供非流式问答和 SSE 流式问答接口。", 0.88)));

        String answer = fallbackAnswerService.serviceUnavailableSummary("系统支持哪些问答方式？", retrievalContext);

        Assertions.assertTrue(answer.contains("聊天模型暂时不可用"));
        Assertions.assertTrue(answer.contains("demo-kb.md"));
        Assertions.assertTrue(answer.contains("SSE"));
    }
}
