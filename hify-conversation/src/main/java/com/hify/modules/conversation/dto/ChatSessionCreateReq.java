package com.hify.modules.conversation.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChatSessionCreateReq {

    private String title;

    @NotNull(message = "请选择 Agent")
    private Long agentId;

    private Long knowledgeId;

    private Long workflowId;

    private String userId;
}
