package com.hify.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_workflow_node")
public class WorkflowNodePo extends BaseEntity {

    @TableField("workflow_id")
    private Long workflowId;

    @TableField("node_id")
    private String nodeId;

    private String type;
    private String label;

    @TableField("position_x")
    private Double positionX;

    @TableField("position_y")
    private Double positionY;

    @TableField("config_json")
    private String configJson;
}
