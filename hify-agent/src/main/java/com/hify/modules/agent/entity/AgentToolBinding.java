package com.hify.modules.agent.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agent_tool")
public class AgentToolBinding extends BaseEntity {

    @TableField("agent_id")
    private Long agentId;

    @TableField("tool_id")
    private Long toolId;
}
