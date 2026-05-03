package com.hify.modules.mcp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.mcp.entity.McpServerPo;
import com.hify.modules.mcp.entity.McpToolPo;
import com.hify.modules.mcp.mapper.McpServerMapper;
import com.hify.modules.mcp.mapper.McpToolMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class McpServerService {

    private final McpServerMapper serverMapper;
    private final McpToolMapper toolMapper;
    private final McpClientService clientService;

    public IPage<McpServerPo> list(int page, int size) {
        return serverMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<McpServerPo>().orderByDesc(McpServerPo::getCreatedAt));
    }

    public McpServerPo getById(Long id) {
        McpServerPo po = serverMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "MCP Server 不存在");
        return po;
    }

    public List<McpToolPo> getTools(Long serverId) {
        return toolMapper.selectList(new LambdaQueryWrapper<McpToolPo>()
                .eq(McpToolPo::getServerId, serverId));
    }

    @Transactional
    public McpServerPo create(McpServerPo po) {
        if (po.getStatus() == null) po.setStatus(1);
        serverMapper.insert(po);
        return po;
    }

    @Transactional
    public McpServerPo update(Long id, McpServerPo po) {
        McpServerPo existing = serverMapper.selectById(id);
        if (existing == null) throw new BizException(ErrorCode.NOT_FOUND, "MCP Server 不存在");
        if (po.getName() != null) existing.setName(po.getName());
        if (po.getDescription() != null) existing.setDescription(po.getDescription());
        if (po.getServerType() != null) existing.setServerType(po.getServerType());
        if (po.getCommand() != null) existing.setCommand(po.getCommand());
        if (po.getArgs() != null) existing.setArgs(po.getArgs());
        if (po.getUrl() != null) existing.setUrl(po.getUrl());
        if (po.getHeadersJson() != null) existing.setHeadersJson(po.getHeadersJson());
        if (po.getConfigJson() != null) existing.setConfigJson(po.getConfigJson());
        if (po.getStatus() != null) existing.setStatus(po.getStatus());
        serverMapper.updateById(existing);
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        McpServerPo po = serverMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "MCP Server 不存在");

        List<String> agents = serverMapper.findDependentAgents(id);
        if (!agents.isEmpty()) {
            throw new BizException(ErrorCode.CONFLICT,
                    "无法删除：以下 Agent 正在使用该 Server 的工具 — " + String.join("、", agents));
        }
        serverMapper.deleteById(id);
        toolMapper.delete(new LambdaQueryWrapper<McpToolPo>().eq(McpToolPo::getServerId, id));
    }

    public Map<String, Object> testConnection(Long id) {
        McpServerPo po = serverMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "MCP Server 不存在");

        try {
            List<McpClientService.ToolInfo> tools = clientService.listTools(po.getUrl());
            // replace old tools with full schema
            toolMapper.delete(new LambdaQueryWrapper<McpToolPo>().eq(McpToolPo::getServerId, id));
            for (var t : tools) {
                McpToolPo po2 = new McpToolPo();
                po2.setServerId(id);
                po2.setName(t.getName());
                po2.setDescription(t.getDescription());
                po2.setInputSchema(t.getInputSchema());
                toolMapper.insert(po2);
            }
            return Map.of("success", true, "toolCount", tools.size());
        } catch (Exception e) {
            return Map.of("success", false, "error", e.getMessage());
        }
    }
}
