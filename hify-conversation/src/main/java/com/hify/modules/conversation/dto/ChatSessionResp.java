package com.hify.modules.conversation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatSessionResp {

    private Long id;
    private String title;
    private Long agentId;
    private String agentName;
    private String modelName;
    private String userId;
    private String status;
    private LocalDateTime lastMessageAt;
    private Long messageCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
