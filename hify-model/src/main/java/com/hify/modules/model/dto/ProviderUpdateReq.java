package com.hify.modules.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProviderUpdateReq {

    @NotBlank(message = "名称不能为空")
    private String name;

    @NotBlank(message = "类型不能为空")
    private String type;

    private String apiKey;
    private String baseUrl;
    private Integer displayOrder;
    private String status;
}
