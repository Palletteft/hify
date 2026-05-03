package com.hify.modules.mcp.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.mcp.entity.McpServerPo;
import com.hify.modules.mcp.entity.McpToolPo;
import com.hify.modules.mcp.service.McpServerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/mcp-servers")
@RequiredArgsConstructor
public class McpController {

    private final McpServerService service;

    @GetMapping
    public PageResult<List<McpServerPo>> list(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(service.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<McpServerPo> get(@PathVariable Long id) {
        return Result.ok(service.getById(id));
    }

    @GetMapping("/{id}/tools")
    public Result<List<McpToolPo>> tools(@PathVariable Long id) {
        return Result.ok(service.getTools(id));
    }

    @PostMapping
    public Result<McpServerPo> create(@RequestBody McpServerPo po) {
        return Result.ok(service.create(po));
    }

    @PutMapping("/{id}")
    public Result<McpServerPo> update(@PathVariable Long id, @RequestBody McpServerPo po) {
        return Result.ok(service.update(id, po));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/test")
    public Result<Map<String, Object>> testConnection(@PathVariable Long id) {
        return Result.ok(service.testConnection(id));
    }
}
