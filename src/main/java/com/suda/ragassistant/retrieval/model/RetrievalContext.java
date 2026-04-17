package com.suda.ragassistant.retrieval.model;

import java.util.List;

public record RetrievalContext(
        String kbId,
        List<RetrievedChunk> references
) {

    public boolean isEmpty() {
        return references == null || references.isEmpty();
    }

    public int hitCount() {
        return references == null ? 0 : references.size();
    }

    public String renderForPrompt() {
        if (isEmpty()) {
            return "未命中任何知识片段。";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < references.size(); i++) {
            RetrievedChunk chunk = references.get(i);
            builder.append("【片段").append(i + 1).append("】")
                    .append("文件=").append(chunk.filename())
                    .append(", chunkIndex=").append(chunk.chunkIndex())
                    .append(", score=").append(String.format("%.4f", chunk.score()))
                    .append("\n")
                    .append(chunk.content())
                    .append("\n\n");
        }
        return builder.toString();
    }
}
