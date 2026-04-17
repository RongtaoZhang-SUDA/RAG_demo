package com.suda.ragassistant.conversation.repository;

import com.suda.ragassistant.conversation.domain.ConversationMessageEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessageEntity, String> {

    List<ConversationMessageEntity> findTop20BySessionIdOrderByCreatedAtDesc(String sessionId);

    List<ConversationMessageEntity> findBySessionIdOrderByCreatedAtAsc(String sessionId);
}
