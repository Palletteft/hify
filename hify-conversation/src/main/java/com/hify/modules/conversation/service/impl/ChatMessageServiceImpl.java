package com.hify.modules.conversation.service.impl;

import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.common.llm.ChatMessage;
import com.hify.common.llm.ChatRequest;
import com.hify.common.llm.ChatResponse;
import com.hify.common.llm.OpenAiAdapter;
import com.hify.common.llm.ProviderAdapter;
import com.hify.common.util.JsonUtil;
import com.hify.modules.agent.entity.AgentPo;
import com.hify.modules.agent.entity.AgentToolBinding;
import com.hify.modules.agent.mapper.AgentMapper;
import com.hify.modules.agent.mapper.AgentToolBindingMapper;
import com.hify.modules.conversation.dto.ChatMessageResp;
import com.hify.modules.knowledge.service.DocumentProcessor;
import com.hify.modules.knowledge.service.EmbeddingService;
import com.hify.modules.workflow.engine.WorkflowEngine;
import com.hify.modules.mcp.entity.McpServerPo;
import com.hify.modules.mcp.entity.McpToolPo;
import com.hify.modules.mcp.mapper.McpServerMapper;
import com.hify.modules.mcp.mapper.McpToolMapper;
import com.hify.modules.mcp.service.McpClientService;
import com.hify.modules.conversation.entity.ChatMessagePo;
import com.hify.modules.conversation.entity.ChatSessionPo;
import com.hify.modules.conversation.mapper.ChatMessageMapper;
import com.hify.modules.conversation.mapper.ChatSessionMapper;
import com.hify.modules.conversation.service.ChatMessageService;
import com.hify.modules.model.entity.ModelConfigPo;
import com.hify.modules.model.entity.ProviderPo;
import com.hify.modules.model.mapper.ModelConfigMapper;
import com.hify.modules.model.mapper.ProviderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMessageService {

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final AgentMapper agentMapper;
    private final ModelConfigMapper modelMapper;
    private final ProviderMapper providerMapper;
    private final EmbeddingService embeddingService;
    private final DocumentProcessor documentProcessor;
    private final WorkflowEngine workflowEngine;
    private final AgentToolBindingMapper bindingMapper;
    private final McpToolMapper mcpToolMapper;
    private final McpServerMapper mcpServerMapper;
    private final McpClientService mcpClientService;

    @Override
    public void sendMessage(Long sessionId, String content, PrintWriter writer) {
        ChatSessionPo session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");

        AgentPo agent = agentMapper.selectById(session.getAgentId());
        if (agent == null) throw new BizException(ErrorCode.NOT_FOUND, "Agent 不存在");

        // 🆕 对话级或 Agent 级绑了工作流 → 走工作流引擎
        Long wfId = session.getWorkflowId() != null ? session.getWorkflowId() : agent.getWorkflowId();
        if (wfId != null) {
            // 1. 保存用户消息
            final int userIdx = nextMessageIndex(sessionId);
            ChatMessagePo userMsg = new ChatMessagePo();
            userMsg.setSessionId(sessionId); userMsg.setRole("user");
            userMsg.setContent(content); userMsg.setMessageIndex(userIdx);
            messageMapper.insert(userMsg);

            // 2. 执行工作流引擎，用 ByteArrayOutputStream 捕获输出
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            java.io.PrintWriter captureWriter = new java.io.PrintWriter(buf, true);
            Map<String, Object> input = new java.util.HashMap<>();
            input.put("user_input", content); input.put("session_id", sessionId);
            workflowEngine.execute(wfId, input, captureWriter);
            captureWriter.flush();

            // 3. 解析捕获的 SSE 输出提取完整文本
            StringBuilder responseText = new StringBuilder();
            for (String line : buf.toString().split("\n")) {
                if (line.startsWith("data:") && !line.contains("[DONE]") && !line.contains("[ERROR]")) {
                    String t = line.substring(5).trim();
                    if (!t.isEmpty()) responseText.append(t);
                }
            }

            // 4. 保存 AI 回复
            ChatMessagePo aiMsg = new ChatMessagePo();
            aiMsg.setSessionId(sessionId); aiMsg.setRole("assistant");
            aiMsg.setContent(responseText.toString()); aiMsg.setMessageIndex(userIdx + 1);
            messageMapper.insert(aiMsg);

            // 5. 更新会话 + 把原始 SSE 推给前端
            session.setLastMessageAt(LocalDateTime.now());
            sessionMapper.updateById(session);
            writer.write(buf.toString());
            writer.flush();
            return;
        }

        ModelConfigPo model = modelMapper.selectById(agent.getModelId());
        if (model == null) throw new BizException(ErrorCode.NOT_FOUND, "绑定的模型不存在");

        ProviderPo provider = providerMapper.selectById(model.getProviderId());
        if (provider == null) throw new BizException(ErrorCode.NOT_FOUND, "Provider 不存在");

        final int userIdx = nextMessageIndex(sessionId);
        final int aiIdx = userIdx + 1;

        // 1. 保存用户消息
        ChatMessagePo userMsg = new ChatMessagePo();
        userMsg.setSessionId(sessionId);
        userMsg.setRole("user");
        userMsg.setContent(content);
        userMsg.setMessageIndex(userIdx);
        messageMapper.insert(userMsg);

        // 2. 构建 ChatRequest
        List<ChatMessage> messages = buildMessages(agent, sessionId, content);
        ChatRequest request = ChatRequest.builder()
                .modelId(model.getModelId())
                .messages(messages)
                .temperature(mergeParam(agent.getParamsJson(), model.getParamsJson(), "temperature", 0.7))
                .maxTokens(mergeParam(agent.getParamsJson(), model.getParamsJson(), "max_tokens", 4096.0).intValue())
                .build();

        // 3. 创建 Adapter
        ProviderAdapter adapter = createAdapter(provider);

        // 4. 加载工具列表（如果有绑定）
        loadToolDefinitions(agent.getId(), request);

        // 5. 流式输出
        try {
            StringBuilder full = new StringBuilder();

            // 5a. 有工具时先做非流式调用检测 tool_calls
            if (request.getTools() != null && !request.getTools().isEmpty()) {
                ChatResponse firstResp = adapter.chat(request);
                if ("tool_calls".equals(firstResp.getFinishReason()) && firstResp.getToolCalls() != null) {
                    for (ChatResponse.ToolCall tc : firstResp.getToolCalls()) {
                        String toolResult;
                        try {
                            McpToolPo tool = mcpToolMapper.selectList(
                                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<McpToolPo>()
                                            .eq(McpToolPo::getName, tc.getName())).stream().findFirst().orElse(null);
                            if (tool == null) {
                                toolResult = "Error: tool '" + tc.getName() + "' not found";
                            } else {
                                McpServerPo server = mcpServerMapper.selectById(tool.getServerId());
                                String serverUrl = server != null ? server.getUrl() : "";
                                toolResult = mcpClientService.callTool(serverUrl, tc.getName(), tc.getArguments());
                            }
                        } catch (Exception e) {
                            toolResult = "Error: " + e.getMessage();
                        }
                        // add as user message so LLM sees tool result as context
                        messages.add(ChatMessage.user("[工具调用结果] " + tc.getName() + ": " + toolResult));
                    }
                    request.setMessages(messages);
                    request.setTools(null);
                }
            }

            // 5b. 流式调用
            ChatResponse resp = adapter.streamChat(request, chunk -> {
                full.append(chunk);
                try {
                    String sse = chunk.replace("\\", "\\\\").replace("\n", "\\n");
                    writer.write("data:" + sse + "\n\n");
                    writer.flush();
                } catch (Exception e) {
                    log.warn("write chunk failed: {}", e.getMessage());
                }
            });

            // 5. 保存 AI 回复
            ChatMessagePo aiMsg = new ChatMessagePo();
            aiMsg.setSessionId(sessionId);
            aiMsg.setRole("assistant");
            aiMsg.setContent(full.toString());
            aiMsg.setMessageIndex(aiIdx);
            aiMsg.setTokenCount(resp.getCompletionTokens());
            messageMapper.insert(aiMsg);

            // 6. 更新会话
            session.setLastMessageAt(LocalDateTime.now());
            sessionMapper.updateById(session);

            writer.write("data:[DONE]\n\n");
            writer.flush();
        } catch (Exception e) {
            log.error("LLM call failed", e);
            try {
                ChatMessagePo errMsg = new ChatMessagePo();
                errMsg.setSessionId(sessionId);
                errMsg.setRole("assistant");
                errMsg.setContent("[错误] " + e.getMessage());
                errMsg.setMessageIndex(aiIdx);
                messageMapper.insert(errMsg);
                writer.write("data:[ERROR] " + e.getMessage().replace("\n", " ") + "\n\n");
                writer.flush();
            } catch (Exception ignored) {}
        } finally {
            try { writer.close(); } catch (Exception ignored) {}
        }
    }

    @Override
    public List<ChatMessageResp> getHistory(Long sessionId, int limit) {
        List<ChatMessagePo> list = messageMapper.selectHistory(sessionId, limit);
        return list.stream().map(po -> {
            ChatMessageResp resp = new ChatMessageResp();
            BeanUtils.copyProperties(po, resp);
            return resp;
        }).collect(Collectors.toList());
    }

    // ---- internal ----

    private List<ChatMessage> buildMessages(AgentPo agent, Long sessionId, String userContent) {
        List<ChatMessage> messages = new ArrayList<>();

        // system prompt with optional RAG injection
        String systemPrompt = (agent.getSystemPrompt() != null && !agent.getSystemPrompt().isBlank())
                ? agent.getSystemPrompt() : "";
        Long sessionKbId = sessionMapper.selectById(sessionId).getKnowledgeId();
        String ragContext = buildRagContext(agent, userContent, sessionKbId);
        if (!ragContext.isEmpty()) {
            systemPrompt += "\n\n" + ragContext;
        }
        if (!systemPrompt.isBlank()) {
            messages.add(ChatMessage.system(systemPrompt));
        }

        // history (most recent first, so reverse)
        List<ChatMessagePo> history = messageMapper.selectHistory(sessionId,
                mergeParam(agent.getParamsJson(), null, "max_context_turns", 20.0).intValue());
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessagePo h = history.get(i);
            messages.add(new ChatMessage(h.getRole(), h.getContent()));
        }

        // current user message
        messages.add(ChatMessage.user(userContent));
        return messages;
    }

    private ProviderAdapter createAdapter(ProviderPo provider) {
        @SuppressWarnings("unchecked")
        Map<String, String> auth = JsonUtil.fromJson(provider.getAuthConfig(), Map.class);
        String apiKey = auth.getOrDefault("apiKey", "");
        String baseUrl = auth.getOrDefault("baseUrl", "");

        return switch (provider.getType()) {
            case "openai", "openai-compatible" -> new OpenAiAdapter(
                    new com.hify.common.http.LlmHttpClient(), apiKey, baseUrl);
            default -> throw new BizException(ErrorCode.BAD_REQUEST,
                    "暂不支持的 Provider 类型: " + provider.getType());
        };
    }

    private int nextMessageIndex(Long sessionId) {
        return messageMapper.selectHistory(sessionId, 1).stream()
                .findFirst().map(m -> m.getMessageIndex() + 1).orElse(0);
    }

    private void loadToolDefinitions(Long agentId, ChatRequest request) {
        var bindings = bindingMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AgentToolBinding>()
                        .eq(AgentToolBinding::getAgentId, agentId));
        if (bindings.isEmpty()) return;

        List<ChatRequest.ToolDef> tools = new ArrayList<>();
        for (var b : bindings) {
            McpToolPo tool = mcpToolMapper.selectById(b.getToolId());
            if (tool == null) continue;
            ChatRequest.ToolDef def = new ChatRequest.ToolDef();
            def.setName(tool.getName());
            def.setDescription(tool.getDescription() != null ? tool.getDescription() : "");
            if (tool.getInputSchema() != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> params = JsonUtil.fromJson(tool.getInputSchema(), Map.class);
                    def.setParameters(params);
                } catch (Exception ignored) {}
            }
            tools.add(def);
        }
        request.setTools(tools);
    }

    private String buildRagContext(AgentPo agent, String userContent, Long sessionKbId) {
        Long kbId = sessionKbId != null ? sessionKbId : agent.getKnowledgeId();
        if (kbId == null) {
            log.debug("No knowledge base for this conversation");
            return "";
        }

        try {
            long t0 = System.currentTimeMillis();
            double[] queryVec = embeddingService.embedSingle(userContent);
            List<String> chunks = documentProcessor.searchSimilar(queryVec, 3, 0.3);
            long elapsed = System.currentTimeMillis() - t0;

            log.info("[RAG] agent={}, kb={}, retrieved {} chunks ({}ms)",
                    agent.getId(), kbId, chunks.size(), elapsed);

            if (chunks.isEmpty()) return "";

            StringBuilder sb = new StringBuilder();
            sb.append("请基于以下参考资料回答用户问题。\n");
            sb.append("如果资料中没有相关信息，直接说\"我没有找到相关资料\"，不要编造。\n\n");
            sb.append("【参考资料】\n");
            for (int i = 0; i < chunks.size(); i++) {
                sb.append("[").append(i + 1).append("] ").append(chunks.get(i)).append("\n");
            }
            return sb.toString();
        } catch (Exception e) {
            log.warn("[RAG] retrieval failed: {}", e.getMessage());
            return "";
        }
    }

    private Double mergeParam(String agentJson, String modelJson, String key, Double fallback) {
        Double v = extractParam(agentJson, key);
        if (v != null) return v;
        v = extractParam(modelJson, key);
        return v != null ? v : fallback;
    }

    private Double extractParam(String json, String key) {
        if (json == null) return null;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = JsonUtil.fromJson(json, Map.class);
            Object val = map.get(key);
            return val instanceof Number n ? n.doubleValue() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
