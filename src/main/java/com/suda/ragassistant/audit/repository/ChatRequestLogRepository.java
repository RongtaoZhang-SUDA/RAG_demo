package com.suda.ragassistant.audit.repository;

import com.suda.ragassistant.audit.domain.ChatRequestLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatRequestLogRepository extends JpaRepository<ChatRequestLogEntity, Long> {
}
