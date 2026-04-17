package com.suda.ragassistant.conversation.service;

import com.suda.ragassistant.common.api.ErrorCode;
import com.suda.ragassistant.common.exception.BusinessException;
import com.suda.ragassistant.common.util.IdGenerator;
import com.suda.ragassistant.conversation.domain.ConversationMessageEntity;
import com.suda.ragassistant.conversation.domain.ConversationSessionEntity;
import com.suda.ragassistant.conversation.domain.MessageRole;
import com.suda.ragassistant.conversation.dto.ConversationMessageResponse;
import com.suda.ragassistant.conversation.dto.CreateSessionRequest;
import com.suda.ragassistant.conversation.dto.SessionResponse;
import com.suda.ragassistant.conversation.repository.ConversationMessageRepository;
import com.suda.ragassistant.conversation.repository.ConversationSessionRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ConversationService {

    private final ConversationSessionRepository sessionRepository;
    private final ConversationMessageRepository messageRepository;

    public ConversationService(
            ConversationSessionRepository sessionRepository,
            ConversationMessageRepository messageRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public SessionResponse createSession(CreateSessionRequest request) {
        ConversationSessionEntity session = new ConversationSessionEntity();
        session.setId(IdGenerator.shortUuid());
        session.setKbId(StringUtils.hasText(request.kbId()) ? request.kbId().trim() : "default");
        session.setTitle(StringUtils.hasText(request.title()) ? request.title().trim() : "新建会话");
        sessionRepository.save(session);
        return new SessionResponse(session.getId(), session.getKbId(), session.getTitle(), session.getCreatedAt());
    }

    @Transactional
    public ConversationSessionEntity getOrCreateSession(String sessionId, String kbId) {
        if (StringUtils.hasText(sessionId)) {
            return sessionRepository.findById(sessionId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND, "会话不存在", HttpStatus.NOT_FOUND));
        }
        ConversationSessionEntity session = new ConversationSessionEntity();
        session.setId(IdGenerator.shortUuid());
        session.setKbId(StringUtils.hasText(kbId) ? kbId.trim() : "default");
        session.setTitle("自动创建会话");
        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public ConversationSessionEntity requireSession(String sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND, "会话不存在", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<ConversationMessageEntity> recentMessages(String sessionId, int maxSize) {
        List<ConversationMessageEntity> messages = new ArrayList<>(messageRepository.findTop20BySessionIdOrderByCreatedAtDesc(sessionId));
        messages.sort(Comparator.comparing(ConversationMessageEntity::getCreatedAt));
        if (messages.size() <= maxSize) {
            return messages;
        }
        return messages.subList(messages.size() - maxSize, messages.size());
    }

    @Transactional(readOnly = true)
    public List<ConversationMessageResponse> listMessages(String sessionId) {
        requireSession(sessionId);
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
                .stream()
                .map(entity -> new ConversationMessageResponse(
                        entity.getId(),
                        entity.getRole(),
                        entity.getContent(),
                        entity.getFallbackType(),
                        entity.getLatencyMs(),
                        entity.getHitCount(),
                        entity.getCreatedAt()))
                .toList();
    }

    @Transactional
    public ConversationMessageEntity saveUserMessage(String sessionId, String content) {
        return saveMessage(sessionId, MessageRole.USER, content, null, null, null);
    }

    @Transactional
    public ConversationMessageEntity saveAssistantMessage(
            String sessionId,
            String content,
            String fallbackType,
            Long latencyMs,
            Integer hitCount
    ) {
        return saveMessage(sessionId, MessageRole.ASSISTANT, content, fallbackType, latencyMs, hitCount);
    }

    private ConversationMessageEntity saveMessage(
            String sessionId,
            MessageRole role,
            String content,
            String fallbackType,
            Long latencyMs,
            Integer hitCount
    ) {
        ConversationMessageEntity message = new ConversationMessageEntity();
        message.setId(IdGenerator.shortUuid());
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setFallbackType(fallbackType);
        message.setLatencyMs(latencyMs);
        message.setHitCount(hitCount);
        return messageRepository.save(message);
    }
}
