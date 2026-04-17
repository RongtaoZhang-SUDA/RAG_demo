package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ReadableFallbackAnswerService {

    public String retrievalEmpty(String question) {
        return """
                当前知识库未检索到足够相关的资料，因此我先不给出不可靠的结论。
                建议你尝试：
                1. 换一个更具体的问题表述；
                2. 指明文档中的功能名、模块名或关键术语；
                3. 先确认相关资料已经上传并完成索引。
                当前问题：%s
                """.formatted(question);
    }

    public String timeoutSummary(String question, RetrievalContext retrievalContext) {
        return buildReferenceSummary(
                "模型在限定时间内没有完成回答，我先基于检索到的知识片段整理一份摘要答案。",
                question,
                retrievalContext.references(),
                "如需更完整的自然语言总结，可以稍后重试。");
    }

    public String serviceUnavailableSummary(String question, RetrievalContext retrievalContext) {
        return buildReferenceSummary(
                "当前聊天模型暂时不可用，但检索已经命中相关知识，我先给你一份基于知识片段的摘要答案。",
                question,
                retrievalContext.references(),
                "等模型服务恢复后，可以再追问一次获取更自然的完整回答。");
    }

    public String rateLimited() {
        return "当前请求过于频繁，系统已触发限流保护，请稍后再试。";
    }

    public String serviceUnavailable() {
        return "当前模型服务或检索服务暂时不可用，我还不能稳定生成答案，请稍后重试。";
    }

    private String buildReferenceSummary(
            String intro,
            String question,
            List<RetrievedChunk> references,
            String outro
    ) {
        StringBuilder builder = new StringBuilder(intro).append("\n\n");
        for (int i = 0; i < Math.min(3, references.size()); i++) {
            RetrievedChunk chunk = references.get(i);
            builder.append(i + 1)
                    .append(". 来源文件《")
                    .append(chunk.filename())
                    .append("》");
            if (chunk.chunkIndex() >= 0) {
                builder.append("的片段 ").append(chunk.chunkIndex());
            }
            builder.append("：")
                    .append(trimChunk(chunk.content()))
                    .append("\n");
        }
        builder.append("\n").append(outro)
                .append("\n当前问题：")
                .append(question);
        return builder.toString();
    }

    private String trimChunk(String content) {
        if (!StringUtils.hasText(content)) {
            return "无可用内容。";
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 180 ? normalized : normalized.substring(0, 180) + "...";
    }
}
