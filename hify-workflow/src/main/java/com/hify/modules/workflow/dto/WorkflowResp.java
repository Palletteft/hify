package com.hify.modules.workflow.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class WorkflowResp {
    private Long id;
    private String name;
    private String description;
    private String status;
    private List<NodeDto> nodes;
    private List<EdgeDto> edges;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    public static class NodeDto {
        private String nodeId;
        private String type;
        private String label;
        private Double positionX;
        private Double positionY;
        private String configJson;
    }

    @Data
    public static class EdgeDto {
        private String edgeId;
        private String sourceNode;
        private String targetNode;
        private String condition;
        private String label;
    }
}
