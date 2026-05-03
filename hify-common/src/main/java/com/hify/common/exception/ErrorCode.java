package com.hify.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    // ==================== 通用错误 ====================
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    CONFLICT(409, "资源冲突"),
    RATE_LIMITED(429, "请求过于频繁，请稍后重试"),
    INTERNAL_ERROR(500, "系统内部错误"),
    SERVICE_UNAVAILABLE(503, "服务暂不可用"),

    // ==================== 模型管理 (model) ====================
    MODEL_NOT_FOUND(1001, "模型不存在"),
    MODEL_CONFIG_INVALID(1002, "模型配置无效"),
    MODEL_CONNECTION_FAILED(1003, "模型连通性测试失败"),

    // ==================== Agent 配置 (agent) ====================
    AGENT_NOT_FOUND(2001, "Agent 不存在"),
    AGENT_CONFIG_INVALID(2002, "Agent 配置无效"),

    // ==================== 对话引擎 (conversation) ====================
    CONVERSATION_NOT_FOUND(3001, "对话不存在"),
    MESSAGE_SEND_FAILED(3002, "消息发送失败"),

    // ==================== 知识库 RAG (knowledge) ====================
    KNOWLEDGE_NOT_FOUND(4001, "知识库不存在"),
    DOCUMENT_UPLOAD_FAILED(4002, "文档上传失败"),
    VECTORIZE_FAILED(4003, "向量化处理失败"),

    // ==================== 工作流 (workflow) ====================
    WORKFLOW_NOT_FOUND(5001, "工作流不存在"),
    WORKFLOW_EXECUTION_FAILED(5002, "工作流执行失败"),

    // ==================== MCP 工具 (mcp) ====================
    MCP_NOT_FOUND(6001, "MCP 工具不存在"),
    MCP_CONNECTION_FAILED(6002, "MCP 工具连接失败"),

    // ==================== LLM 调用 ====================
    LLM_ERROR(9001, "LLM 调用失败"),
    LLM_TIMEOUT(9002, "LLM 调用超时"),
    ;

    private final int code;
    private final String message;
}
