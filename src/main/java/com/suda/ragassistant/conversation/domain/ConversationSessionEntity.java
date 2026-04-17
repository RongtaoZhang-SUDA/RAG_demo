package com.suda.ragassistant.conversation.domain;

import com.suda.ragassistant.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "conversation_session")
public class ConversationSessionEntity extends BaseTimeEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "kb_id", nullable = false, length = 64)
    private String kbId;

    @Column(length = 255)
    private String title;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getKbId() {
        return kbId;
    }

    public void setKbId(String kbId) {
        this.kbId = kbId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
