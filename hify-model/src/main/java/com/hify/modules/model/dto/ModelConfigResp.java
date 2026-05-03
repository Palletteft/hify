package com.hify.modules.model.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ModelConfigResp {

    private Long id;
    private Long providerId;
    private String modelId;
    private String displayName;
    private Integer contextWindow;
    private Integer maxOutputTokens;
    private Integer enabled;
    private Integer isDefault;
    private String paramsJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
