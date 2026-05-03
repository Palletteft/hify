package com.hify.common.llm;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class ChatResponse {
    private String content;
    private String finishReason;
    private int completionTokens;
    private List<ToolCall> toolCalls;

    public ChatResponse(String content, String finishReason, int completionTokens) {
        this(content, finishReason, completionTokens, null);
    }

    public static ChatResponse error(String message) {
        return new ChatResponse(null, "error", 0, null);
    }

    @Data
    @AllArgsConstructor
    public static class ToolCall {
        private String id;
        private String name;
        private Map<String, Object> arguments;
    }
}
