package com.suda.ragassistant.knowledge.domain;

import com.suda.ragassistant.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "kb_chunk")
public class KbChunkEntity extends BaseTimeEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "document_id", nullable = false, length = 64)
    private String documentId;

    @Column(name = "kb_id", nullable = false, length = 64)
    private String kbId;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(name = "char_start_pos", nullable = false)
    private int charStartPos;

    @Column(name = "char_end_pos", nullable = false)
    private int charEndPos;

    @Lob
    @Column(nullable = false)
    private String content;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getKbId() {
        return kbId;
    }

    public void setKbId(String kbId) {
        this.kbId = kbId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public int getCharStartPos() {
        return charStartPos;
    }

    public void setCharStartPos(int charStartPos) {
        this.charStartPos = charStartPos;
    }

    public int getCharEndPos() {
        return charEndPos;
    }

    public void setCharEndPos(int charEndPos) {
        this.charEndPos = charEndPos;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
