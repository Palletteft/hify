package com.hify.modules.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hify.modules.workflow.model.WorkflowDefinition;
import com.hify.modules.workflow.model.WorkflowNode;
import org.springframework.stereotype.Component;

@Component
public class WorkflowParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public WorkflowDefinition parse(String definition) {
        try {
            return MAPPER.readValue(definition, WorkflowDefinition.class);
        } catch (Exception e) {
            throw new RuntimeException("工作流 JSON 解析失败", e);
        }
    }

    public String toJson(WorkflowDefinition def) {
        try {
            return MAPPER.writeValueAsString(def);
        } catch (Exception e) {
            throw new RuntimeException("工作流序列化失败", e);
        }
    }

    /** 按 node.id 查找节点的类型安全方式 */
    public <T extends WorkflowNode> T findNode(WorkflowDefinition def, String nodeId, Class<T> type) {
        return def.getNodes().stream()
                .filter(n -> n.getId().equals(nodeId))
                .map(type::cast)
                .findFirst()
                .orElse(null);
    }

    /** 查找从指定节点出发的所有边 */
    public WorkflowDefinition.Edge findNextEdge(WorkflowDefinition def, String nodeId, String condition) {
        return def.getEdges().stream()
                .filter(e -> e.getFrom().equals(nodeId)
                        && (e.getCondition() == null || e.getCondition().equals(condition)))
                .findFirst()
                .orElse(null);
    }
}
