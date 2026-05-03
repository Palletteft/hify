package com.hify.modules.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.agent.dto.AgentCreateReq;
import com.hify.modules.agent.dto.AgentResp;
import com.hify.modules.agent.dto.AgentUpdateReq;
import com.hify.modules.agent.entity.AgentPo;
import com.hify.modules.agent.entity.AgentToolPo;
import com.hify.modules.agent.entity.AgentToolBinding;
import com.hify.modules.agent.mapper.AgentMapper;
import com.hify.modules.agent.mapper.AgentToolBindingMapper;
import com.hify.modules.agent.mapper.AgentToolMapper;
import com.hify.modules.agent.service.AgentService;
import com.hify.modules.mcp.entity.McpServerPo;
import com.hify.modules.mcp.entity.McpToolPo;
import com.hify.modules.mcp.mapper.McpServerMapper;
import com.hify.modules.mcp.mapper.McpToolMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final AgentMapper agentMapper;
    private final AgentToolMapper agentToolMapper;
    private final AgentToolBindingMapper bindingMapper;
    private final McpToolMapper mcpToolMapper;
    private final McpServerMapper mcpServerMapper;

    @Override
    public IPage<AgentResp> list(int page, int pageSize) {
        return agentMapper.selectPageWithInfo(Page.of(page, pageSize));
    }

    @Override
    @Cacheable(cacheNames = "agent-cache", key = "#id")
    public AgentResp getById(Long id) {
        AgentResp resp = agentMapper.selectDetailById(id);
        if (resp == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "Agent 不存在");
        }
        return resp;
    }

    @Override
    public AgentResp create(AgentCreateReq req) {
        AgentPo po = new AgentPo();
        BeanUtils.copyProperties(req, po);
        if (po.getStatus() == null) {
            po.setStatus("active");
        }
        agentMapper.insert(po);
        return getById(po.getId());
    }

    @Override
    @CacheEvict(cacheNames = "agent-cache", key = "#id")
    @Transactional
    public AgentResp update(Long id, AgentUpdateReq req) {
        AgentPo po = agentMapper.selectById(id);
        if (po == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "Agent 不存在");
        }
        BeanUtils.copyProperties(req, po);
        po.setKnowledgeId(req.getKnowledgeId()); // null values skipped by copyProperties
        agentMapper.updateById(po);
        return getById(id);
    }

    @Override
    @CacheEvict(cacheNames = "agent-cache", key = "#id")
    @Transactional
    public void delete(Long id) {
        AgentPo po = agentMapper.selectById(id);
        if (po == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "Agent 不存在");
        }
        List<String> sessions = agentMapper.findDependentSessions(id);
        if (!sessions.isEmpty()) {
            throw new BizException(ErrorCode.CONFLICT,
                    "无法删除：以下对话正在使用该 Agent — " + String.join("、", sessions));
        }
        agentMapper.deleteById(id);
        agentToolMapper.delete(new LambdaQueryWrapper<AgentToolPo>()
                .eq(AgentToolPo::getAgentId, id));
    }

    // ========== Tool Binding ==========

    public List<Long> getToolBindings(Long agentId) {
        return bindingMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AgentToolBinding>()
                        .eq(AgentToolBinding::getAgentId, agentId))
                .stream().map(AgentToolBinding::getToolId).collect(Collectors.toList());
    }

    @Transactional
    public void bindTools(Long agentId, List<Long> toolIds) {
        AgentPo agent = agentMapper.selectById(agentId);
        if (agent == null) throw new BizException(ErrorCode.NOT_FOUND, "Agent 不存在");

        if (toolIds != null && toolIds.size() > 10) {
            throw new BizException(ErrorCode.BAD_REQUEST, "最多绑定 10 个工具");
        }

        // validate each tool exists and its server is enabled
        if (toolIds != null) {
            for (Long tid : toolIds) {
                McpToolPo tool = mcpToolMapper.selectById(tid);
                if (tool == null) throw new BizException(ErrorCode.NOT_FOUND, "工具 " + tid + " 不存在");
                McpServerPo server = mcpServerMapper.selectById(tool.getServerId());
                if (server == null || server.getStatus() != 1) {
                    throw new BizException(ErrorCode.BAD_REQUEST,
                            "工具 " + tid + " 所属的 MCP Server 不存在或已停用");
                }
            }
        }

        // replace all bindings
        bindingMapper.physicalDeleteByAgentId(agentId);
        if (toolIds != null) {
            for (Long tid : toolIds) {
                AgentToolBinding b = new AgentToolBinding();
                b.setAgentId(agentId); b.setToolId(tid);
                bindingMapper.insert(b);
            }
        }
    }
}
