package com.hify.modules.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_model_config")
public class ModelConfigPo extends BaseEntity {

    @TableField("provider_id")
    private Long providerId;

    @TableField("model_id")
    private String modelId;

    @TableField("display_name")
    private String displayName;

    @TableField("context_window")
    private Integer contextWindow;

    @TableField("max_output_tokens")
    private Integer maxOutputTokens;

    private Integer enabled;

    @TableField("is_default")
    private Integer isDefault;

    @TableField("params_json")
    private String paramsJson;
}
