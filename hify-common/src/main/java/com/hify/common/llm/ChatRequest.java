package com.hify.common.llm;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ChatRequest {
    private String modelId;
    private List<ChatMessage> messages;
    private Double temperature;
    private Integer maxTokens;
    private List<ToolDef> tools;

    @Data
    public static class ToolDef {
        private String name;
        private String description;
        private Map<String, Object> parameters;
    }
}
