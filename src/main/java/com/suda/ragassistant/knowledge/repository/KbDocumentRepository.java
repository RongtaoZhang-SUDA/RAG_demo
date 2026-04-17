package com.suda.ragassistant.knowledge.repository;

import com.suda.ragassistant.knowledge.domain.KbDocumentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KbDocumentRepository extends JpaRepository<KbDocumentEntity, String> {

    List<KbDocumentEntity> findByKbIdOrderByCreatedAtDesc(String kbId);
}
