package com.hify.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.hify.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_workflow_execution")
public class WorkflowExecutionPo extends BaseEntity {

    @TableField("workflow_id")
    private Long workflowId;

    @TableField("session_id")
    private Long sessionId;

    private String status;

    @TableField("current_node_id")
    private String currentNodeId;

    @TableField("variables")
    private String variables;

    @TableField("error_msg")
    private String errorMsg;

    @TableField("started_at")
    private LocalDateTime startedAt;

    @TableField("finished_at")
    private LocalDateTime finishedAt;
}
