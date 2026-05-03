package com.hify.modules.mcp.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_mcp_tool")
public class McpToolPo extends BaseEntity {

    @TableField("server_id")
    private Long serverId;

    private String name;
    private String description;

    @TableField("input_schema")
    private String inputSchema;
}
