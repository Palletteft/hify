package com.hify.modules.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.agent.entity.AgentToolBinding;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface AgentToolBindingMapper extends BaseMapper<AgentToolBinding> {

    @Delete("DELETE FROM agent_tool WHERE agent_id = #{agentId}")
    void physicalDeleteByAgentId(@Param("agentId") Long agentId);
}
