package com.hify.modules.workflow.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.workflow.dto.WorkflowCreateReq;
import com.hify.modules.workflow.dto.WorkflowResp;
import com.hify.modules.workflow.entity.WorkflowPo;
import com.hify.modules.workflow.engine.WorkflowEngine;
import com.hify.modules.workflow.service.WorkflowService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowService workflowService;
    private final WorkflowEngine workflowEngine;

    @GetMapping
    public PageResult<List<WorkflowPo>> list(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(workflowService.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<WorkflowResp> get(@PathVariable Long id) {
        return Result.ok(workflowService.getById(id));
    }

    @PostMapping
    public Result<WorkflowResp> create(@Valid @RequestBody WorkflowCreateReq req) {
        WorkflowPo po = new WorkflowPo();
        po.setName(req.getName());
        po.setDescription(req.getDescription());
        po.setStatus(req.getStatus());
        return Result.ok(workflowService.create(po, req.getNodes(), req.getEdges()));
    }

    @PutMapping("/{id}")
    public Result<WorkflowResp> update(@PathVariable Long id, @Valid @RequestBody WorkflowCreateReq req) {
        WorkflowPo po = new WorkflowPo();
        po.setName(req.getName());
        po.setDescription(req.getDescription());
        po.setStatus(req.getStatus());
        return Result.ok(workflowService.update(id, po, req.getNodes(), req.getEdges()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workflowService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        workflowService.publish(id);
        return Result.ok();
    }

    @PostMapping("/{id}/execute")
    public void execute(@PathVariable Long id,
                        @RequestBody Map<String, Object> input,
                        jakarta.servlet.http.HttpServletResponse response) throws Exception {
        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        java.io.PrintWriter writer = response.getWriter();
        workflowEngine.execute(id, input, writer);
    }
}
