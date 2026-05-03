package com.hify.modules.mcp.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_mcp_server")
public class McpServerPo extends BaseEntity {

    private String name;
    private String description;

    @TableField("server_type")
    private String serverType;

    private String command;
    private String args;
    private String url;

    @TableField("headers_json")
    private String headersJson;

    @TableField("config_json")
    private String configJson;

    private Integer status;
}
