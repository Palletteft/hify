package com.hify.modules.workflow.model;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class WorkflowDefinition {
    private List<WorkflowNode> nodes;
    private List<Edge> edges;
    private Map<String, Object> variables;

    @Data
    public static class Edge {
        private String from;
        private String to;
        private String condition; // "true" / "false" for condition branches, null for direct
    }
}
