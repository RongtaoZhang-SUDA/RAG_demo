package com.suda.ragassistant.conversation.repository;

import com.suda.ragassistant.conversation.domain.ConversationSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationSessionRepository extends JpaRepository<ConversationSessionEntity, String> {
}
