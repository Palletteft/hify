package com.hify.modules.workflow.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = WorkflowNode.StartNode.class,  name = "start"),
    @JsonSubTypes.Type(value = WorkflowNode.EndNode.class,    name = "end"),
    @JsonSubTypes.Type(value = WorkflowNode.LlmNode.class,    name = "llm"),
    @JsonSubTypes.Type(value = WorkflowNode.ConditionNode.class, name = "condition"),
    @JsonSubTypes.Type(value = WorkflowNode.CodeNode.class,   name = "code"),
    @JsonSubTypes.Type(value = WorkflowNode.ToolNode.class,   name = "tool"),
})
public abstract class WorkflowNode {
    private String id;
    private String label;

    @Data @EqualsAndHashCode(callSuper = true)
    public static class StartNode extends WorkflowNode {}

    @Data @EqualsAndHashCode(callSuper = true)
    public static class EndNode extends WorkflowNode {}

    @Data @EqualsAndHashCode(callSuper = true)
    public static class LlmNode extends WorkflowNode {
        private LlmConfig config;
        @Data public static class LlmConfig {
            private Long modelId;
            private Double temperature;
            private String systemPrompt;
        }
    }

    @Data @EqualsAndHashCode(callSuper = true)
    public static class ConditionNode extends WorkflowNode {
        private ConditionConfig config;
        @Data public static class ConditionConfig {
            private String variable;
            private String operator;
            private String value;
        }
    }

    @Data @EqualsAndHashCode(callSuper = true)
    public static class CodeNode extends WorkflowNode {
        private CodeConfig config;
        @Data public static class CodeConfig {
            private String language;
            private String code;
        }
    }

    @Data @EqualsAndHashCode(callSuper = true)
    public static class ToolNode extends WorkflowNode {
        private ToolConfig config;
        @Data public static class ToolConfig {
            private Long mcpServerId;
            private String toolName;
        }
    }
}
