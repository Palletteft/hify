package com.hify.modules.workflow.engine;

import lombok.Data;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hify.common.http.LlmHttpClient;
import com.hify.modules.workflow.entity.WorkflowExecutionPo;
import com.hify.modules.workflow.entity.WorkflowNodePo;
import com.hify.modules.workflow.entity.WorkflowPo;
import com.hify.modules.workflow.mapper.WorkflowEdgeMapper;
import com.hify.modules.workflow.mapper.WorkflowExecutionMapper;
import com.hify.modules.workflow.mapper.WorkflowNodeMapper;
import com.hify.modules.workflow.mapper.WorkflowMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 工作流执行引擎 —— 单线程同步执行模型。
 * <p>
 * 协作关系：线程池（外部 asyncExecutor）启动本引擎 → ExecutionContext 全程持有变量 →
 * NodeExecutor 体系按节点类型分发 → 核心循环逐节点推进。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowEngine {

    private static final Pattern TEMPLATE = Pattern.compile("\\{\\{(\\w+(\\.\\w+)*)\\}\\}");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final WorkflowMapper wfMapper;
    private final WorkflowNodeMapper nodeMapper;
    private final WorkflowEdgeMapper edgeMapper;
    private final WorkflowExecutionMapper execMapper;
    private final JdbcTemplate pgJdbcTemplate;
    private final LlmHttpClient llmClient;

    // ================================================================
    // 核心循环
    // ================================================================

    /** 执行工作流，结果通过 writer 流式输出。由外部 asyncExecutor 线程池调用。 */
    public void execute(Long workflowId, Map<String, Object> input, PrintWriter writer) {
        WorkflowPo wf = wfMapper.selectById(workflowId);
        if (wf == null) { writer.write("data:[ERROR] workflow not found\n\n"); writer.flush(); return; }

        List<WorkflowNodePo> nodes = nodeMapper.selectByWorkflowId(workflowId);
        List<Map<String, Object>> edges = edgeMapper.selectEdgesByWorkflowId(workflowId);
        if (nodes.isEmpty()) { writer.write("data:[ERROR] workflow has no nodes\n\n"); writer.flush(); return; }

        // 1. 初始化上下文 + 执行记录
        ExecutionContext ctx = new ExecutionContext(input, nodes, edges, llmClient);
        WorkflowExecutionPo exec = new WorkflowExecutionPo();
        exec.setWorkflowId(workflowId);
        exec.setSessionId(ctx.getVar("session_id") instanceof Number n ? n.longValue() : null);
        exec.setStatus("running");
        exec.setStartedAt(LocalDateTime.now());
        execMapper.insert(exec);

        // 2. 从 start 节点开始
        String currentNodeId = findStartNode(nodes);
        int maxSteps = 500;
        int step = 0;

        while (step++ < maxSteps) {
            WorkflowNodePo node = ctx.getNode(currentNodeId);
            if (node == null) {
                log.error("Node not found: {}", currentNodeId);
                break;
            }

            log.debug("[WF:{}] Step {}: {} ({})", workflowId, step, node.getLabel(), node.getType());

            // 3. 按类型分发
            NodeExecutor executor = selectExecutor(node.getType());
            NodeResult result;
            try {
                result = executor.execute(node, ctx);
            } catch (Exception e) {
                log.error("[WF:{}] Node {} failed: {}", workflowId, node.getNodeId(), e.getMessage());
                exec.setStatus("failed");
                exec.setErrorMsg(e.getMessage());
                exec.setFinishedAt(LocalDateTime.now());
                execMapper.updateById(exec);
                writer.write("data:[ERROR] " + e.getMessage() + "\n\n");
                writer.flush();
                return;
            }

            // 4. end 节点 → 停止，流式输出最终结果
            if ("end".equals(node.getType())) {
                String finalOutput = Objects.toString(ctx.getVar("__result"),
                        Objects.toString(ctx.getVar(node.getNodeId() + "_output"), "done"));
                exec.setStatus("completed");
                exec.setFinishedAt(LocalDateTime.now());
                execMapper.updateById(exec);
                writer.write("data:" + finalOutput + "\n\n");
                writer.write("data:[DONE]\n\n");
                writer.flush();
                return;
            }

            // 5. 找下一条边
            currentNodeId = findNextNode(edges, currentNodeId, result);
            if (currentNodeId == null) {
                log.warn("[WF:{}] No next edge from {}", workflowId, node.getNodeId());
                break;
            }
        }

        if (step >= maxSteps) {
            writer.write("data:[ERROR] workflow exceeded max steps\n\n");
        }
        writer.flush();
    }

    // ================================================================
    // 节点分发
    // ================================================================

    private NodeExecutor selectExecutor(String type) {
        return switch (type) {
            case "start"     -> StartNodeExecutor.INSTANCE;
            case "end"       -> EndNodeExecutor.INSTANCE;
            case "llm"       -> new LlmNodeExecutor();
            case "condition" -> new ConditionNodeExecutor();
            case "code"      -> new CodeNodeExecutor(pgJdbcTemplate);
            default -> throw new IllegalArgumentException("Unknown node type: " + type);
        };
    }

    private String findStartNode(List<WorkflowNodePo> nodes) {
        return nodes.stream().filter(n -> "start".equals(n.getType()))
                .findFirst().map(WorkflowNodePo::getNodeId).orElseThrow();
    }

    private String findNextNode(List<Map<String, Object>> edges, String fromId, NodeResult result) {
        if (result != null && result.getNextNodeId() != null) return result.getNextNodeId();
        String cond = result != null ? result.getCondition() : null;
        return edges.stream()
                .filter(e -> fromId.equals(e.get("source_node")))
                .filter(e -> {
                    Object c = e.get("condition");
                    return c == null || Objects.toString(c, "").isEmpty()
                            || Objects.toString(c).equals(cond);
                })
                .findFirst()
                .map(e -> (String) e.get("target_node"))
                .orElse(null);
    }

    // ================================================================
    // ExecutionContext —— 变量池 + 模板渲染
    // ================================================================

    public static class ExecutionContext {
        private final Map<String, Object> vars;
        private final Map<String, WorkflowNodePo> nodeMap;
        private final LlmHttpClient llmClient;

        ExecutionContext(Map<String, Object> input, List<WorkflowNodePo> nodes,
                         List<Map<String, Object>> edges, LlmHttpClient llmClient) {
            this.vars = new HashMap<>(input);
            this.nodeMap = new HashMap<>();
            for (var n : nodes) nodeMap.put(n.getNodeId(), n);
            this.llmClient = llmClient;
        }

        public WorkflowNodePo getNode(String nodeId) { return nodeMap.get(nodeId); }
        public Object getVar(String key) { return vars.get(key); }
        public void setVar(String key, Object val) {
            // store every node output as {nodeId}_output for traceability
            vars.put(key, val);
        }

        /** 模板渲染：把 "查询 WHERE id={{order_id}}" 中的 {{order_id}} 替换成变量值 */
        public String render(String template) {
            if (template == null) return "";
            Matcher m = TEMPLATE.matcher(template);
            StringBuilder sb = new StringBuilder();
            while (m.find()) {
                String key = m.group(1);
                Object val = vars.get(key);
                m.appendReplacement(sb, val == null ? "" : Matcher.quoteReplacement(val.toString()));
            }
            m.appendTail(sb);
            return sb.toString();
        }

        /** 解析节点 configJson 中的配置 */
        public <T> T parseConfig(String configJson, Class<T> clazz) {
            if (configJson == null) return null;
            try { return MAPPER.readValue(configJson, clazz); }
            catch (Exception e) { throw new RuntimeException("解析节点配置失败", e); }
        }

        public LlmHttpClient getLlmClient() { return llmClient; }
    }

    // ================================================================
    // NodeExecutor 体系 —— 每种类型一个 Executor
    // ================================================================

    interface NodeExecutor { NodeResult execute(WorkflowNodePo node, ExecutionContext ctx); }

    enum StartNodeExecutor implements NodeExecutor {
        INSTANCE;
        public NodeResult execute(WorkflowNodePo node, ExecutionContext ctx) {
            ctx.setVar(node.getNodeId() + "_output", "started");
            return NodeResult.of(null, null);
        }
    }

    enum EndNodeExecutor implements NodeExecutor {
        INSTANCE;
        public NodeResult execute(WorkflowNodePo node, ExecutionContext ctx) {
            // __result 在 LLM 节点的上游已设置
            return NodeResult.of(null, null);
        }
    }

    /** LLM 节点：渲染 systemPrompt → 调 LLM → 存输出 */
    static class LlmNodeExecutor implements NodeExecutor {
        public NodeResult execute(WorkflowNodePo node, ExecutionContext ctx) {
            var config = ctx.parseConfig(node.getConfigJson(), LlmConfig.class);
            if (config == null) throw new RuntimeException("LLM node missing config");

            String prompt = ctx.render(config.getSystemPrompt());
            String body;
            try {
                var bodyNode = MAPPER.createObjectNode();
                bodyNode.put("model", "deepseek-chat");
                var msgs = bodyNode.putArray("messages");
                var msg = msgs.addObject();
                msg.put("role", "user");
                msg.put("content", prompt);
                bodyNode.put("temperature", config.getTemperature() != null ? config.getTemperature() : 0.7);
                body = MAPPER.writeValueAsString(bodyNode);
            } catch (Exception e) { throw new RuntimeException("Failed to build LLM request", e); }

            String resp = ctx.getLlmClient().post(
                    "https://api.deepseek.com/v1/chat/completions",
                    Map.of("Authorization", "Bearer " + System.getenv().getOrDefault("DEEPSEEK_API_KEY", "sk-d278098cedd944eca86d214eed98edc6")),
                    body);

            // extract content from response
            try {
                var root = MAPPER.readTree(resp);
                String text = root.path("choices").get(0).path("message").path("content").asText().trim();
                log.info("[WF:LLM] raw content='{}', after trim='{}'",
                        resp.length() > 300 ? resp.substring(0, 300) : resp, text);
                text = stripCodeBlock(text);
                log.info("[WF:LLM] after stripCodeBlock='{}'", text);
                ctx.setVar(node.getNodeId() + "_output", text);
                ctx.setVar("__result", text); // last LLM output → final result
            } catch (Exception e) {
                ctx.setVar(node.getNodeId() + "_output", resp);
            }
            return NodeResult.of(null, null);
        }

        private String stripCodeBlock(String s) {
            if (s == null) return "";
            String t = s.trim();
            if (t.startsWith("```")) {
                int start = t.indexOf('\n');
                int end = t.lastIndexOf("```");
                if (start >= 0 && end > start) t = t.substring(start, end).trim();
            }
            // also strip quotes/braces if the LLM returns JSON with a plain string value
            try {
                var node = MAPPER.readTree(t);
                if (node.isTextual()) t = node.asText();
                else if (node.has("order_number")) t = node.get("order_number").asText();
            } catch (Exception ignored) {}
            return t.trim();
        }

        @Data static class LlmConfig { private Long modelId; private Double temperature; private String systemPrompt; }
    }

    /** 条件分支节点：比较变量值，返回 condition 用于边匹配 */
    static class ConditionNodeExecutor implements NodeExecutor {
        public NodeResult execute(WorkflowNodePo node, ExecutionContext ctx) {
            var config = ctx.parseConfig(node.getConfigJson(), CondConfig.class);
            if (config == null) return NodeResult.of(null, "true");

            Object actual = ctx.getVar(config.getVariable());
            String actualStr = actual != null ? actual.toString() : "";
            String expected = ctx.render(config.getValue());

            boolean match = switch (config.getOperator()) {
                case "equals"     -> actualStr.equals(expected);
                case "not_equals" -> !actualStr.equals(expected);
                case "contains"   -> actualStr.contains(expected);
                default -> false;
            };
            ctx.setVar(node.getNodeId() + "_result", match);
            return NodeResult.of(null, String.valueOf(match));
        }

        @Data static class CondConfig { private String variable; private String operator; private String value; }
    }

    /** 代码节点：支持 SQL，将模板渲染后执行 */
    static class CodeNodeExecutor implements NodeExecutor {
        private final JdbcTemplate pg;

        CodeNodeExecutor(JdbcTemplate pg) { this.pg = pg; }

        public NodeResult execute(WorkflowNodePo node, ExecutionContext ctx) {
            var config = ctx.parseConfig(node.getConfigJson(), CodeConfig.class);
            if (config == null || config.getCode() == null) throw new RuntimeException("Code node missing config");

            String rendered = ctx.render(config.getCode());
            Object result;
            if ("sql".equals(config.getLanguage())) {
                result = pg.queryForList(rendered);
            } else {
                result = "unsupported: " + config.getLanguage();
            }
            ctx.setVar(node.getNodeId() + "_output", result);
            return NodeResult.of(null, null);
        }

        @Data static class CodeConfig { private String language; private String code; }
    }
}
