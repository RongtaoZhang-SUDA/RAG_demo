package com.suda.ragassistant.chat.service;

import com.suda.ragassistant.retrieval.model.RetrievalContext;
import com.suda.ragassistant.retrieval.model.RetrievedChunk;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FallbackAnswerService {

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
        List<RetrievedChunk> references = retrievalContext.references();
        StringBuilder builder = new StringBuilder("""
                模型在限定时间内未完成响应，我先基于检索到的知识片段给你一个摘要版答案：

                """);
        for (int i = 0; i < Math.min(3, references.size()); i++) {
            RetrievedChunk chunk = references.get(i);
            builder.append(i + 1)
                    .append(". 来源文件《")
                    .append(chunk.filename())
                    .append("》的相关内容：")
                    .append(chunk.content())
                    .append("\n");
        }
        builder.append("\n如需更完整回答，可以稍后重试。当前问题：").append(question);
        return builder.toString();
    }

    public String rateLimited() {
        return "当前请求过于频繁，系统已触发限流保护，请稍后再试。";
    }

    public String serviceUnavailable() {
        return "当前模型服务或检索服务暂时不可用，我还不能稳定生成答案，请稍后重试。";
    }
}
