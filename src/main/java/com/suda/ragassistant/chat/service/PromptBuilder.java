package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.conversation.domain.ConversationMessageEntity;
import com.suda.ragassistant.retrieval.model.RetrievalContext;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    public String buildSystemPrompt(RetrievalContext retrievalContext, List<ConversationMessageEntity> historyMessages) {
        StringBuilder builder = new StringBuilder("""
                你是一个中文 RAG 知识库问答助手。
                你的回答必须严格基于给定的知识片段，不要编造事实。
                如果资料不足，请明确说明“根据当前知识库无法确认”。
                回答时优先给出结论，再补充简洁依据。

                已检索知识片段：
                """);
        builder.append(retrievalContext.renderForPrompt()).append("\n");
        builder.append("最近对话上下文：\n");
        if (historyMessages == null || historyMessages.isEmpty()) {
            builder.append("无历史对话。\n");
        }
        else {
            historyMessages.forEach(message -> builder.append(message.getRole().name())
                    .append(": ")
                    .append(message.getContent())
                    .append("\n"));
        }
        return builder.toString();
    }

    public String buildUserPrompt(String question) {
        return """
                请根据给定资料回答下面的问题。
                如果引用资料不足，请直接说明不足点。

                当前问题：
                %s
                """.formatted(question);
    }
}
