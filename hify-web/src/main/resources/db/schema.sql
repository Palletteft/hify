-- ============================================================
-- Hify 数据库初始化 DDL
-- 引擎: InnoDB, 字符集: utf8mb4, 排序规则: utf8mb4_unicode_ci
-- ============================================================

CREATE DATABASE IF NOT EXISTS hify
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE hify;

-- ============================================================
-- t_provider — LLM 提供商
-- ============================================================
-- 鉴权统一用 auth_config JSON 存储，不同 type 对应的结构见注释
CREATE TABLE t_provider (
  id              BIGINT          NOT NULL AUTO_INCREMENT,
  name            VARCHAR(64)     NOT NULL COMMENT '提供商名称',
  type            VARCHAR(24)     NOT NULL COMMENT 'openai / openai-compatible / claude / ollama / gemini',
  auth_config     TEXT            DEFAULT NULL COMMENT '鉴权配置 JSON',
  status          VARCHAR(16)     NOT NULL DEFAULT 'active' COMMENT 'active / error / disabled',
  display_order   INT             NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
  last_health_at  DATETIME(3)     DEFAULT NULL COMMENT '最近一次健康检测时间',
  last_health_ms  INT             DEFAULT NULL COMMENT '最近一次响应耗时(ms)',
  last_health_err VARCHAR(256)    DEFAULT NULL COMMENT '最近一次健康检测错误信息',
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted         TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_type_created (type, deleted, created_at),
  INDEX idx_status_created (status, deleted, created_at)
) ENGINE=InnoDB COMMENT='LLM 提供商';

/*
   auth_config 设计 —— 按 type 不同，JSON 结构不同：

   openai:
     { "auth": "bearer", "apiKey": "sk-...", "baseUrl": "https://api.openai.com/v1" }

   openai-compatible:
     { "auth": "bearer", "apiKey": "sk-...", "baseUrl": "https://api.deepseek.com/v1" }
     说明：消息格式与 OpenAI 完全一致，只需改 baseUrl + apiKey 即可接入
     适用：DeepSeek、Moonshot、Azure OpenAI、硅基流动(SiliconFlow)、智谱(GLM, 兼容模式)

   claude:
     { "auth": "x-api-key", "apiKey": "sk-ant-...", "baseUrl": "https://api.anthropic.com/v1" }
     说明：消息格式不同，system 独立字段，需要 ClaudeAdapter

   ollama:
     { "auth": "none", "baseUrl": "http://localhost:11434/v1" }
     说明：消息格式用 OpenAI 兼容端点，无需 API Key，但 auth 为空表示无认证

   gemini (二期):
     { "auth": "url-param", "apiKey": "AIza...", "baseUrl": "https://generativelanguage.googleapis.com/v1beta" }
     说明：消息格式完全不同(contents+parts)，适配成本最高，放二期
*/

-- ============================================================
-- t_model_config — 模型配置（一个 Provider 下可有多个模型）
-- ============================================================
CREATE TABLE t_model_config (
  id               BIGINT          NOT NULL AUTO_INCREMENT,
  provider_id      BIGINT          NOT NULL COMMENT 'FK → t_provider.id',
  model_id         VARCHAR(64)     NOT NULL COMMENT '模型标识 (gpt-4o / claude-sonnet-4-6 / gemini-2.5-flash)',
  display_name     VARCHAR(128)    DEFAULT NULL COMMENT '展示名称',
  context_window   INT             DEFAULT NULL COMMENT '上下文窗口大小',
  max_output_tokens INT            DEFAULT NULL COMMENT '最大输出 token 数',
  enabled          TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用',
  is_default       TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否该 Provider 下的默认模型',
  params_json      TEXT            DEFAULT NULL COMMENT '默认参数 JSON (temperature, max_tokens, top_p...)',
  created_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted          TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_provider_created (provider_id, deleted, created_at),
  INDEX idx_provider_model (provider_id, deleted, model_id, enabled)
) ENGINE=InnoDB COMMENT='模型配置';

/*
   params_json 示例:
     { "temperature": 0.7, "max_tokens": 4096, "top_p": 1.0 }

   一个 Provider 下的典型数据示例:
   ┌──────────────────────────────────────────────────────────────┐
   │ Provider: OpenAI Cloud (type=openai)                        │
   │                                                              │
   │ model_id: gpt-4.1            display: GPT-4.1           1M  │
   │ model_id: gpt-4.1-mini       display: GPT-4.1 Mini      1M  │
   │ model_id: gpt-4.1-nano       display: GPT-4.1 Nano      1M  │
   │ model_id: o3                 display: O3 Reasoning     200K  │
   └──────────────────────────────────────────────────────────────┘
   ┌──────────────────────────────────────────────────────────────┐
   │ Provider: DeepSeek (type=openai-compatible)                  │
   │                                                              │
   │ model_id: deepseek-chat      display: DeepSeek-V3.2    128K  │
   │ model_id: deepseek-reasoner  display: DeepSeek-R1      128K  │
   └──────────────────────────────────────────────────────────────┘
*/

-- ============================================================
-- t_mcp_server — MCP 工具服务器
-- ============================================================
CREATE TABLE t_mcp_server (
  id           BIGINT          NOT NULL AUTO_INCREMENT,
  name         VARCHAR(64)     NOT NULL COMMENT '服务名称',
  description  VARCHAR(256)    DEFAULT NULL,
  server_type  VARCHAR(16)     NOT NULL COMMENT 'stdio / sse / http',
  command      VARCHAR(256)    DEFAULT NULL COMMENT 'stdio 模式启动命令',
  args         VARCHAR(512)    DEFAULT NULL COMMENT 'stdio 模式启动参数',
  url          VARCHAR(256)    DEFAULT NULL COMMENT 'sse/http 模式 URL',
  headers_json TEXT            DEFAULT NULL COMMENT 'HTTP 请求头 JSON',
  config_json  TEXT            DEFAULT NULL COMMENT '其他配置 JSON',
  status       TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted      TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_status_created (status, deleted, created_at)
) ENGINE=InnoDB COMMENT='MCP 工具服务器';

-- ============================================================
-- t_agent — Agent 配置
-- ============================================================
CREATE TABLE t_agent (
  id             BIGINT          NOT NULL AUTO_INCREMENT,
  name           VARCHAR(64)     NOT NULL COMMENT 'Agent 名称',
  description    VARCHAR(256)    DEFAULT NULL,
  system_prompt  MEDIUMTEXT      DEFAULT NULL COMMENT '系统提示词',
  model_id       BIGINT          NOT NULL COMMENT 'FK → t_model_config.id',
  knowledge_id   BIGINT          DEFAULT NULL COMMENT 'FK → t_knowledge_base.id (预留)',
  params_json    TEXT            DEFAULT NULL COMMENT '参数覆盖 JSON: {temperature, max_tokens, top_p}，不填则用模型默认值',
  status         VARCHAR(16)     NOT NULL DEFAULT 'active' COMMENT 'active / disabled',
  created_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted        TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_model_created (model_id, deleted, created_at),
  INDEX idx_status_created (status, deleted, created_at)
) ENGINE=InnoDB COMMENT='Agent 配置';

-- ============================================================
-- t_agent_tool — Agent 与 MCP 工具关联
-- ============================================================
CREATE TABLE t_agent_tool (
  id            BIGINT          NOT NULL AUTO_INCREMENT,
  agent_id      BIGINT          NOT NULL COMMENT 'FK → t_agent.id',
  mcp_server_id BIGINT          NOT NULL COMMENT 'FK → t_mcp_server.id',
  tool_name     VARCHAR(128)    NOT NULL COMMENT '工具名称',
  enabled       TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted       TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE INDEX uk_agent_tool (agent_id, mcp_server_id, tool_name, deleted),
  INDEX idx_agent_created (agent_id, deleted, created_at)
) ENGINE=InnoDB COMMENT='Agent 与 MCP 工具关联';

-- ============================================================
-- RAG 知识库
-- ============================================================

-- t_knowledge_base — 知识库
CREATE TABLE t_knowledge_base (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  name            VARCHAR(128) NOT NULL COMMENT '知识库名称',
  description     VARCHAR(512) DEFAULT NULL,
  embedding_model VARCHAR(64)  NOT NULL DEFAULT 'text-embedding-3-small' COMMENT '向量化模型',
  chunk_size      INT          NOT NULL DEFAULT 500 COMMENT '分块大小（字符数）',
  chunk_overlap   INT          NOT NULL DEFAULT 50 COMMENT '分块重叠（字符数）',
  status          VARCHAR(16)  NOT NULL DEFAULT 'active' COMMENT 'active / disabled',
  created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_status_created (status, deleted, created_at)
) ENGINE=InnoDB COMMENT='知识库';

-- t_knowledge_document — 知识库文档
CREATE TABLE t_knowledge_document (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  knowledge_base_id BIGINT      NOT NULL COMMENT 'FK → t_knowledge_base.id',
  file_name        VARCHAR(256) NOT NULL COMMENT '文件名',
  file_type        VARCHAR(16)  NOT NULL COMMENT 'pdf / txt / md / csv',
  file_size        BIGINT       DEFAULT NULL COMMENT '文件大小（字节）',
  file_path        VARCHAR(512) DEFAULT NULL COMMENT '存储路径（本地 / S3 / MinIO）',
  chunk_count      INT          NOT NULL DEFAULT 0 COMMENT '分块数量',
  status           VARCHAR(16)  NOT NULL DEFAULT 'uploading' COMMENT 'uploading / processing / completed / error',
  error_msg        VARCHAR(512) DEFAULT NULL,
  created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted          TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_kb_created (knowledge_base_id, deleted, created_at),
  INDEX idx_status (status, deleted)
) ENGINE=InnoDB COMMENT='知识库文档';

-- 启用 pgvector 扩展（需要在 PostgreSQL 中执行）
-- CREATE EXTENSION IF NOT EXISTS vector;

-- t_knowledge_chunk — 文档分块 + 向量（存储在 PostgreSQL + pgvector）
-- 注意：此表不在 MySQL 中，在 PostgreSQL 中创建
-- CREATE TABLE t_knowledge_chunk (
--   id            BIGSERIAL    PRIMARY KEY,
--   document_id   BIGINT       NOT NULL,
--   content       TEXT         NOT NULL,
--   chunk_index   INT          NOT NULL DEFAULT 0,
--   token_count   INT          DEFAULT NULL,
--   embedding     vector(1024) DEFAULT NULL,  -- text-embedding-v4 = 1024 维
--   created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
-- );
-- CREATE INDEX idx_chunk_doc ON t_knowledge_chunk (document_id);
-- CREATE INDEX idx_embedding_ivfflat ON t_knowledge_chunk
--   USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

-- ============================================================
-- t_chat_session — 对话会话
-- ============================================================
CREATE TABLE t_chat_session (
  id          BIGINT          NOT NULL AUTO_INCREMENT,
  title       VARCHAR(128)    DEFAULT NULL COMMENT '对话标题',
  agent_id    BIGINT          NOT NULL COMMENT 'FK → t_agent.id',
  user_id     VARCHAR(64)     DEFAULT NULL COMMENT '用户标识',
  status      VARCHAR(16)     NOT NULL DEFAULT 'active' COMMENT 'active / closed',
  last_message_at DATETIME(3) DEFAULT NULL COMMENT '最后消息时间',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted     TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_user_created (user_id, deleted, created_at),
  INDEX idx_agent_created (agent_id, deleted, created_at)
) ENGINE=InnoDB COMMENT='对话会话';

-- ============================================================
-- t_chat_message — 对话消息
-- ============================================================
CREATE TABLE t_chat_message (
  id              BIGINT          NOT NULL AUTO_INCREMENT,
  session_id      BIGINT          NOT NULL COMMENT 'FK → t_chat_session.id',
  role            VARCHAR(16)     NOT NULL COMMENT 'user / assistant / system / tool',
  content         MEDIUMTEXT      DEFAULT NULL COMMENT '消息内容',
  message_index   INT             NOT NULL DEFAULT 0 COMMENT '会话内序号',
  token_count     INT             DEFAULT NULL COMMENT 'Token 消耗数',
  metadata_json   TEXT            DEFAULT NULL COMMENT '扩展元数据 JSON',
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted         TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_session_created (session_id, deleted, created_at, message_index),
  INDEX idx_session_role (session_id, deleted, role)
) ENGINE=InnoDB COMMENT='对话消息';

-- ============================================================
-- t_workflow — 工作流定义（基本信息）
-- ============================================================
CREATE TABLE t_workflow (
  id          BIGINT          NOT NULL AUTO_INCREMENT,
  name        VARCHAR(64)     NOT NULL COMMENT '工作流名称',
  description VARCHAR(256)    DEFAULT NULL,
  status      VARCHAR(16)     NOT NULL DEFAULT 'draft' COMMENT 'draft / published / disabled',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted     TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_status_created (status, deleted, created_at)
) ENGINE=InnoDB COMMENT='工作流定义';

-- t_workflow_node — 工作流节点
-- ============================================================
CREATE TABLE t_workflow_node (
  id          BIGINT          NOT NULL AUTO_INCREMENT,
  workflow_id BIGINT          NOT NULL COMMENT 'FK → t_workflow.id',
  node_id     VARCHAR(32)     NOT NULL COMMENT '节点标识（start/llm_01/branch_01 等）',
  type        VARCHAR(16)     NOT NULL COMMENT 'start / end / llm / condition / code / tool',
  label       VARCHAR(64)     NOT NULL COMMENT '节点显示名称',
  position_x  DOUBLE         DEFAULT 0 COMMENT '前端画布 X 坐标',
  position_y  DOUBLE         DEFAULT 0 COMMENT '前端画布 Y 坐标',
  config_json TEXT            DEFAULT NULL COMMENT '节点配置 JSON，不同 type 结构不同',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted     TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE INDEX uk_workflow_node (workflow_id, node_id, deleted),
  INDEX idx_workflow_created (workflow_id, deleted, created_at)
) ENGINE=InnoDB COMMENT='工作流节点';

-- t_workflow_edge — 工作流连线
-- ============================================================
CREATE TABLE t_workflow_edge (
  id           BIGINT          NOT NULL AUTO_INCREMENT,
  workflow_id  BIGINT          NOT NULL COMMENT 'FK → t_workflow.id',
  edge_id      VARCHAR(32)     NOT NULL COMMENT '连线标识',
  source_node  VARCHAR(32)     NOT NULL COMMENT '起点 node_id',
  target_node  VARCHAR(32)     NOT NULL COMMENT '终点 node_id',
  condition    VARCHAR(64)     DEFAULT NULL COMMENT '条件表达式（"true"/"false"/空=无条件）',
  label        VARCHAR(64)     DEFAULT NULL COMMENT '连线标签',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted      TINYINT(1)      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_workflow_created (workflow_id, deleted, created_at)
) ENGINE=InnoDB COMMENT='工作流连线';

-- t_workflow_execution — 工作流执行记录
CREATE TABLE t_workflow_execution (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  workflow_id      BIGINT       NOT NULL COMMENT 'FK → t_workflow.id',
  session_id       BIGINT       DEFAULT NULL COMMENT 'FK → t_chat_session.id',
  status           VARCHAR(16)  NOT NULL DEFAULT 'running' COMMENT 'running / completed / failed / cancelled',
  current_node_id  VARCHAR(32)  DEFAULT NULL COMMENT '当前执行到的节点 ID',
  variables        JSON         DEFAULT NULL COMMENT '运行时变量快照',
  error_msg        VARCHAR(512) DEFAULT NULL,
  started_at       DATETIME(3)  DEFAULT NULL,
  finished_at      DATETIME(3)  DEFAULT NULL,
  created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted          TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_workflow_created (workflow_id, deleted, created_at),
  INDEX idx_status (status, deleted)
) ENGINE=InnoDB COMMENT='工作流执行记录';

