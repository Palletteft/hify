package com.hify.modules.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AgentUpdateReq {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;

    private String systemPrompt;

    @NotNull(message = "模型不能为空")
    private Long modelId;

    private Long knowledgeId;

    private String paramsJson;

    private String status;
}
