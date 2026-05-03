package com.hify.common.llm;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    /** user / assistant / system / tool */
    private String role;

    private String content;

    /** tool_call_id — only for role=tool messages */
    private String toolCallId;

    public ChatMessage(String role, String content) { this.role = role; this.content = content; }

    public static ChatMessage system(String content) { return new ChatMessage("system", content); }
    public static ChatMessage user(String content) { return new ChatMessage("user", content); }
    public static ChatMessage assistant(String content) { return new ChatMessage("assistant", content); }
    public static ChatMessage tool(String toolCallId, String content) { return new ChatMessage("tool", content, toolCallId); }
}
