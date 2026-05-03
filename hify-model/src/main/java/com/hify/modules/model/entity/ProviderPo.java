package com.hify.modules.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_provider")
public class ProviderPo extends BaseEntity {

    private String name;

    private String type;

    @TableField("auth_config")
    private String authConfig;

    private String status;

    @TableField("display_order")
    private Integer displayOrder;

    @TableField("last_health_at")
    private java.time.LocalDateTime lastHealthAt;

    @TableField("last_health_ms")
    private Integer lastHealthMs;

    @TableField("last_health_err")
    private String lastHealthErr;
}
