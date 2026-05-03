package com.hify.modules.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.modules.agent.dto.AgentResp;
import com.hify.modules.agent.entity.AgentPo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AgentMapper extends BaseMapper<AgentPo> {

    @Select("SELECT a.id, a.name, a.description, '' as system_prompt, a.model_id, a.params_json, " +
            "a.status, a.created_at, a.updated_at, " +
            "m.display_name AS model_name, m.model_id AS model_identifier, " +
            "p.name AS provider_name, p.type AS provider_type, " +
            "k.name AS knowledge_base_name, " +
            "(SELECT COUNT(*) FROM t_agent_tool t WHERE t.agent_id = a.id AND t.deleted = 0) AS tool_count " +
            "FROM t_agent a " +
            "LEFT JOIN t_model_config m ON a.model_id = m.id AND m.deleted = 0 " +
            "LEFT JOIN t_provider p ON m.provider_id = p.id AND p.deleted = 0 " +
            "LEFT JOIN t_knowledge_base k ON a.knowledge_id = k.id AND k.deleted = 0 " +
            "WHERE a.deleted = 0 ORDER BY a.created_at DESC")
    IPage<AgentResp> selectPageWithInfo(Page<AgentResp> page);

    @Select("SELECT a.id, a.name, a.description, a.system_prompt, a.model_id, a.params_json, " +
            "a.status, a.knowledge_id, a.created_at, a.updated_at, " +
            "m.display_name AS model_name, m.model_id AS model_identifier, " +
            "k.name AS knowledge_base_name, " +
            "p.name AS provider_name, p.type AS provider_type " +
            "FROM t_agent a " +
            "LEFT JOIN t_model_config m ON a.model_id = m.id AND m.deleted = 0 " +
            "LEFT JOIN t_provider p ON m.provider_id = p.id AND p.deleted = 0 " +
            "LEFT JOIN t_knowledge_base k ON a.knowledge_id = k.id AND k.deleted = 0 " +
            "WHERE a.id = #{id} AND a.deleted = 0")
    AgentResp selectDetailById(@Param("id") Long id);

    @Select("SELECT c.title FROM t_chat_session c " +
            "WHERE c.agent_id = #{agentId} AND c.deleted = 0")
    List<String> findDependentSessions(@Param("agentId") Long agentId);
}
