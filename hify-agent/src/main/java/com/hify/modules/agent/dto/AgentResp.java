package com.hify.modules.agent.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AgentResp {

    private Long id;
    private String name;
    private String description;
    private String systemPrompt;
    private Long modelId;
    private String modelName;
    private String providerName;
    private String providerType;
    private Long knowledgeId;
    private String knowledgeBaseName;
    private String paramsJson;
    private String status;
    private Long toolCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
