package com.suda.ragassistant.knowledge.repository;

import com.suda.ragassistant.knowledge.domain.KbChunkEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KbChunkRepository extends JpaRepository<KbChunkEntity, String> {

    long countByDocumentId(String documentId);

    List<KbChunkEntity> findByDocumentIdOrderByChunkIndexAsc(String documentId);

    void deleteByDocumentId(String documentId);
}
