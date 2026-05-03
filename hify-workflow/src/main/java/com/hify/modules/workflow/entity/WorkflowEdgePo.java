package com.hify.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_workflow_edge")
public class WorkflowEdgePo extends BaseEntity {

    @TableField("workflow_id")
    private Long workflowId;

    @TableField("edge_id")
    private String edgeId;

    @TableField("source_node")
    private String sourceNode;

    @TableField("target_node")
    private String targetNode;

    @TableField("`condition`")
    private String condition;

    private String label;
}
