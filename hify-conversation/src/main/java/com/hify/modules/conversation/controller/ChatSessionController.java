package com.hify.modules.conversation.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.conversation.dto.ChatSessionCreateReq;
import com.hify.modules.conversation.dto.ChatSessionResp;
import com.hify.modules.conversation.service.ChatSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class ChatSessionController {

    private final ChatSessionService sessionService;

    @GetMapping
    public PageResult<List<ChatSessionResp>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(sessionService.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<ChatSessionResp> get(@PathVariable Long id) {
        return Result.ok(sessionService.getById(id));
    }

    @PostMapping
    public Result<ChatSessionResp> create(@Valid @RequestBody ChatSessionCreateReq req) {
        return Result.ok(sessionService.create(req));
    }

    @PutMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        sessionService.close(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sessionService.delete(id);
        return Result.ok();
    }
}
