package com.hify.modules.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.workflow.entity.WorkflowEdgePo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface WorkflowEdgeMapper extends BaseMapper<WorkflowEdgePo> {

    @Select("SELECT source_node, target_node, `condition` FROM t_workflow_edge WHERE workflow_id = #{workflowId} AND deleted = 0 ORDER BY id")
    List<Map<String, Object>> selectEdgesByWorkflowId(@Param("workflowId") Long workflowId);

    @Delete("DELETE FROM t_workflow_edge WHERE workflow_id = #{workflowId}")
    void physicalDeleteByWorkflowId(@Param("workflowId") Long workflowId);
}
