# RAG知识库问答助手

基于 `Spring Boot 3.5.x + Spring AI + Redis Stack + MySQL + SSE` 的知识库问答后端样板，覆盖文档上传、切分、向量检索、流式问答、多轮会话、统一错误码与 5 类兜底策略。

## 功能概览

- 文档入库：支持 `pdf/docx/md/txt` 上传，异步解析、切分、向量化入库。
- 检索增强问答：通过 Redis Stack 承载向量检索，结合 Spring AI 调用 OpenAI 兼容模型。
- SSE 流式输出：`/api/chat/stream` 按 `meta`、`reference`、`delta`、`fallback`、`done` 事件输出。
- 多轮上下文：会话与消息落库到 MySQL，默认带最近 6 条上下文。
- 稳定性设计：覆盖检索为空、模型超时、参数异常、限流降级、服务不可用 5 类兜底。
- 接口自描述：内置 Swagger UI，便于本地联调和面试演示。

## 环境要求

- JDK 17+
- Maven 3.9+
- MySQL 8.x
- Redis Stack
- OpenAI 兼容模型接口

## 本地准备

1. 加载本地 LLM 环境变量

```powershell
. .\scripts\load-rag-env.local.ps1
```

2. 确认 MySQL 数据库已存在

```sql
CREATE DATABASE rag_assistant DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'rag_user'@'localhost' IDENTIFIED BY 'rag_pass_123';
GRANT ALL PRIVILEGES ON rag_assistant.* TO 'rag_user'@'localhost';
FLUSH PRIVILEGES;
```

3. 启动 Redis Stack

```powershell
docker run -d --name redis-stack -p 6379:6379 -p 8001:8001 redis/redis-stack:latest
```

## 启动项目

编译：

```powershell
mvn -s .mvn/settings.xml -DskipTests compile
```

运行：

```powershell
. .\scripts\load-rag-env.local.ps1
mvn -s .mvn/settings.xml spring-boot:run
```

启动后可访问：

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Redis Insight: [http://localhost:8001](http://localhost:8001)

## 核心接口

### 1. 创建会话

```http
POST /api/sessions
Content-Type: application/json

{
  "kbId": "default",
  "title": "暑期实习项目演示"
}
```

### 2. 上传知识库文档

```http
POST /api/kb/documents?kbId=default
Content-Type: multipart/form-data
file=<your-file>
```

### 3. 查询文档状态

```http
GET /api/kb/documents/{documentId}
```

### 4. 非流式问答

```http
POST /api/chat
Content-Type: application/json

{
  "question": "这个系统有哪些兜底策略？",
  "sessionId": "your-session-id",
  "kbId": "default",
  "topK": 5
}
```

### 5. SSE 流式问答

```http
POST /api/chat/stream
Content-Type: application/json
Accept: text/event-stream

{
  "question": "这个系统有哪些兜底策略？",
  "sessionId": "your-session-id",
  "kbId": "default",
  "topK": 5
}
```

## 数据表

- `kb_document`
- `kb_chunk`
- `conversation_session`
- `conversation_message`
- `chat_request_log`

建表脚本位于：

- `src/main/resources/schema.sql`
- `src/main/resources/sql/init.sql`

## 项目结构

```text
src/main/java/com/suda/ragassistant
├─ common        # 通用响应、配置、异常、请求链路
├─ knowledge     # 文档上传、解析、切分、索引
├─ retrieval     # 向量检索与引用结果组装
├─ chat          # RAG 编排、SSE、兜底与提示词
├─ conversation  # 会话与历史消息
├─ audit         # 请求日志
└─ infra         # LLM、缓存、限流等基础设施
```

## 已实现的兜底策略

- 检索为空：直接返回“未检索到足够知识”的标准答复。
- 模型超时：2.5 秒内未拿到首个有效结果时，降级为“检索摘要答案”。
- 参数异常：统一走全局异常处理，返回标准错误码。
- 限流降级：频繁访问时收缩 `topK` 和上下文条数，超阈值时直接忙碌提示。
- 服务不可用：优先尝试热点缓存，没有缓存则返回标准降级答复。

## 测试

```powershell
mvn -s .mvn/settings.xml test
```
