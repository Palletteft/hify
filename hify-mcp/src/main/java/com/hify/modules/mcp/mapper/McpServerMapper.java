package com.hify.modules.mcp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hify.modules.mcp.entity.McpServerPo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface McpServerMapper extends BaseMapper<McpServerPo> {

    @Select("SELECT a.name FROM t_agent a JOIN t_agent_tool t ON a.id = t.agent_id AND t.deleted = 0 " +
            "WHERE t.mcp_server_id = #{serverId} AND a.deleted = 0")
    List<String> findDependentAgents(@Param("serverId") Long serverId);
}
