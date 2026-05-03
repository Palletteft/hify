package com.hify.modules.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ModelConfigCreateReq {

    @NotNull(message = "Provider 不能为空")
    private Long providerId;

    @NotBlank(message = "模型标识不能为空")
    private String modelId;

    private String displayName;
    private Integer contextWindow;
    private Integer maxOutputTokens;
    private Integer isDefault;
    private String paramsJson;
}
