CREATE TABLE IF NOT EXISTS kb_document (
    id VARCHAR(64) PRIMARY KEY,
    kb_id VARCHAR(64) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_path VARCHAR(512) NOT NULL,
    content_type VARCHAR(128),
    file_size BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    chunk_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR(1000),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_kb_document_kb_id (kb_id),
    INDEX idx_kb_document_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kb_chunk (
    id VARCHAR(64) PRIMARY KEY,
    document_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    chunk_index INT NOT NULL,
    char_start_pos INT NOT NULL,
    char_end_pos INT NOT NULL,
    content TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_kb_chunk_document_id (document_id),
    INDEX idx_kb_chunk_kb_id (kb_id),
    CONSTRAINT fk_kb_chunk_document_id FOREIGN KEY (document_id) REFERENCES kb_document (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS conversation_session (
    id VARCHAR(64) PRIMARY KEY,
    kb_id VARCHAR(64) NOT NULL,
    title VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_conversation_session_kb_id (kb_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS conversation_message (
    id VARCHAR(64) PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    role VARCHAR(16) NOT NULL,
    content TEXT NOT NULL,
    fallback_type VARCHAR(64),
    latency_ms BIGINT,
    hit_count INT,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_conversation_message_session_id (session_id),
    CONSTRAINT fk_conversation_message_session_id FOREIGN KEY (session_id) REFERENCES conversation_session (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_request_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_id VARCHAR(64) NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    question TEXT NOT NULL,
    success_flag TINYINT(1) NOT NULL,
    fallback_type VARCHAR(64),
    top_k INT NOT NULL,
    hit_count INT NOT NULL,
    latency_ms BIGINT NOT NULL,
    answer_preview VARCHAR(1000),
    created_at DATETIME NOT NULL,
    INDEX idx_chat_request_log_request_id (request_id),
    INDEX idx_chat_request_log_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
