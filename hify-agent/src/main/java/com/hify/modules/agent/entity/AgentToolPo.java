package com.hify.modules.agent.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_agent_tool")
public class AgentToolPo extends BaseEntity {

    @TableField("agent_id")
    private Long agentId;

    @TableField("mcp_server_id")
    private Long mcpServerId;

    @TableField("tool_name")
    private String toolName;

    private Integer enabled;
}
