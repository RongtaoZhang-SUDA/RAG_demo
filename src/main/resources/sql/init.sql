CREATE DATABASE rag_assistant DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'rag_user'@'localhost' IDENTIFIED BY 'rag_pass_123';
GRANT ALL PRIVILEGES ON rag_assistant.* TO 'rag_user'@'localhost';
FLUSH PRIVILEGES;
