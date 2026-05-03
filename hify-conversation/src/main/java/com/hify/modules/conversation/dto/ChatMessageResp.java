package com.hify.modules.conversation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessageResp {

    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private Integer messageIndex;
    private Integer tokenCount;
    private String metadataJson;
    private LocalDateTime createdAt;
}
