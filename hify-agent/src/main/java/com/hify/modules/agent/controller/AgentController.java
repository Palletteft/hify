package com.hify.modules.agent.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.agent.dto.AgentCreateReq;
import com.hify.modules.agent.dto.AgentResp;
import com.hify.modules.agent.dto.AgentUpdateReq;
import com.hify.modules.agent.service.AgentService;
import com.hify.modules.agent.service.impl.AgentServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @GetMapping
    public PageResult<List<AgentResp>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(agentService.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<AgentResp> get(@PathVariable Long id) {
        return Result.ok(agentService.getById(id));
    }

    @PostMapping
    public Result<AgentResp> create(@Valid @RequestBody AgentCreateReq req) {
        return Result.ok(agentService.create(req));
    }

    @PutMapping("/{id}")
    public Result<AgentResp> update(@PathVariable Long id,
                                    @Valid @RequestBody AgentUpdateReq req) {
        return Result.ok(agentService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        agentService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/tools")
    public Result<java.util.List<Long>> getToolIds(@PathVariable Long id) {
        var bindings = ((AgentServiceImpl) agentService).getToolBindings(id);
        return Result.ok(bindings);
    }

    @PutMapping("/{id}/tools")
    public Result<Void> bindTools(@PathVariable Long id, @RequestBody java.util.List<Long> toolIds) {
        ((AgentServiceImpl) agentService).bindTools(id, toolIds);
        return Result.ok();
    }
}
