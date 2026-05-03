package com.hify.modules.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class WorkflowCreateReq {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;
    private String status;
    private List<WorkflowResp.NodeDto> nodes;
    private List<WorkflowResp.EdgeDto> edges;
}
