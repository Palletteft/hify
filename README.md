# Hify

AI Agent 开发平台，支持 LLM 模型管理、Agent 配置、RAG 知识库、工作流编排、MCP 工具接入和对话引擎。

## 技术栈

| 层 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.3 + MyBatis-Plus 3.5 |
| 前端 | Vue 3 + TypeScript + Vite + Element Plus |
| 数据库 | MySQL 8.x (业务) + PostgreSQL + pgvector (向量) |
| 缓存 | Redis + Redisson |
| LLM 调用 | OkHttp + SSE 流式输出 |
| 熔断 | Resilience4j |
| PDF 解析 | Apache PDFBox |
| 向量化 | 阿里云 DashScope text-embedding-v4 |

## 功能模块

| 模块 | 说明 |
|------|------|
| **模型管理** | OpenAI / Claude / DeepSeek / Ollama 等多供应商统一管理，支持连通性测试和模型自动同步 |
| **Agent 管理** | 配置 System Prompt、绑定 LLM 模型、绑定知识库、绑定 MCP 工具、绑定工作流 |
| **对话引擎** | 多轮对话 + SSE 流式输出 + RAG 检索增强 + MCP 工具自动调用 + 工作流分发 |
| **知识库 RAG** | 文档上传 → 解析 → 分块 → 向量化 → pgvector 余弦检索 → 注入 LLM 上下文 |
| **工作流** | DAG 编排，支持 LLM / 条件分支 / 代码执行节点，变量模板引擎 |
| **MCP 工具接入** | Server 注册 + 工具发现 + Schema 自动同步 + Agent 绑定 + 对话中自动调用 |

## 项目结构

```
hify/
├── hify-common/          # 公共模块（Result, ErrorCode, MyBatis-Plus, Redis, Jackson, 日志, 熔断）
├── hify-model/           # 模型管理（Provider CRUD, 连通性测试, 健康调度）
├── hify-agent/           # Agent 管理（CRUD, 知识库绑定, 工具绑定, 工作流绑定）
├── hify-conversation/    # 对话引擎（SSE, RAG, MCP工具调用, 工作流分发）
├── hify-knowledge/       # 知识库（文档上传, 解析, 分块, 向量化, pgvector检索）
├── hify-workflow/        # 工作流（CRUD, DAG执行引擎, LLM/Condition/Code节点）
├── hify-mcp/             # MCP Server 管理（注册, 连通测试, 工具发现, 客户端）
├── hify-web/             # Spring Boot 主模块 + 启动类
├── hify-mcp-refund/      # 退款 MCP Server（独立应用, 演示用）
└── hify-frontend/        # Vue 3 前端（设计系统, 管理后台, 对话页面）
```

## 快速启动

### 环境要求

- JDK 21
- Docker Desktop
- Node.js 24+

### 启动中间件

```bash
docker compose up -d
# 启动 Redis + PostgreSQL + pgvector
```

MySQL 需要单独安装或通过 Docker 启动。

### 初始化数据库

```bash
# MySQL: 执行 hify-web/src/main/resources/db/schema.sql
# PostgreSQL: 自动创建 t_knowledge_chunk 表
```

### 启动后端

```bash
./mvnw spring-boot:run -pl hify-web
# 端口 8080
```

### 启动前端

```bash
cd hify-frontend
npm install
npm run dev
# 端口 3000
```

### 启动退款 MCP Server（可选）

```bash
java -jar hify-mcp-refund/target/hify-mcp-refund-1.0.0-SNAPSHOT.jar
# 端口 8091
```

## 设计理念

- **模块化单体**：代码边界清晰，可平滑拆分为微服务
- **OpenAI 兼容优先**：DeepSeek、Moonshot 等只需改 baseUrl + API Key
- **鉴权统一 JSON 存储**：`auth_config` 字段适配 Bearer Token / x-api-key / 无认证
- **单线程同步执行引擎**：工作流不需分布式队列，适合内部团队 50 人使用
- **渐进式采用 MCP**：先 HTTP 直连，再接入 MCP SDK

## License

MIT
