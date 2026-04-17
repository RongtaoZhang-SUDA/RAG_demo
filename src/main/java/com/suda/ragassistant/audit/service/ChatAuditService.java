package com.suda.ragassistant.audit.service;

import com.suda.ragassistant.audit.domain.ChatRequestLogEntity;
import com.suda.ragassistant.audit.repository.ChatRequestLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ChatAuditService {

    private final ChatRequestLogRepository chatRequestLogRepository;

    public ChatAuditService(ChatRequestLogRepository chatRequestLogRepository) {
        this.chatRequestLogRepository = chatRequestLogRepository;
    }

    public void save(
            String requestId,
            String sessionId,
            String kbId,
            String question,
            boolean success,
            String fallbackType,
            int topK,
            int hitCount,
            long latencyMs,
            String answer
    ) {
        ChatRequestLogEntity entity = new ChatRequestLogEntity();
        entity.setRequestId(requestId);
        entity.setSessionId(sessionId);
        entity.setKbId(kbId);
        entity.setQuestion(question);
        entity.setSuccessFlag(success);
        entity.setFallbackType(fallbackType);
        entity.setTopK(topK);
        entity.setHitCount(hitCount);
        entity.setLatencyMs(latencyMs);
        if (StringUtils.hasText(answer)) {
            entity.setAnswerPreview(answer.substring(0, Math.min(answer.length(), 1000)));
        }
        chatRequestLogRepository.save(entity);
    }
}
