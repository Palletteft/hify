package com.hify.modules.agent.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_agent")
public class AgentPo extends BaseEntity {

    private String name;

    private String description;

    @TableField("system_prompt")
    private String systemPrompt;

    @TableField("model_id")
    private Long modelId;

    @TableField("knowledge_id")
    private Long knowledgeId;

    @TableField("workflow_id")
    private Long workflowId;

    @TableField("params_json")
    private String paramsJson;

    private String status;
}
