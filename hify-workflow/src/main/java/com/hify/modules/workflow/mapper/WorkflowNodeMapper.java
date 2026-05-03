package com.hify.modules.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.workflow.entity.WorkflowNodePo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface WorkflowNodeMapper extends BaseMapper<WorkflowNodePo> {

    @Select("SELECT * FROM t_workflow_node WHERE workflow_id = #{workflowId} AND deleted = 0 ORDER BY id")
    List<WorkflowNodePo> selectByWorkflowId(@Param("workflowId") Long workflowId);

    @Delete("DELETE FROM t_workflow_node WHERE workflow_id = #{workflowId}")
    void physicalDeleteByWorkflowId(@Param("workflowId") Long workflowId);
}
