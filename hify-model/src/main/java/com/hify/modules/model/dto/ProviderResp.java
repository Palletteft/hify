package com.hify.modules.model.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProviderResp {

    private Long id;
    private String name;
    private String type;
    private String authConfig;
    private String status;
    private Integer displayOrder;
    private LocalDateTime lastHealthAt;
    private Integer lastHealthMs;
    private String lastHealthErr;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
