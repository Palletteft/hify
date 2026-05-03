package com.hify.modules.conversation.controller;

import com.hify.common.web.Result;
import com.hify.modules.conversation.dto.ChatMessageResp;
import com.hify.modules.conversation.service.ChatMessageService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/sessions/{sessionId}/messages")
@RequiredArgsConstructor
public class ChatMessageController {

    private final ChatMessageService messageService;

    @PostMapping
    public void send(@PathVariable Long sessionId,
                     @RequestBody Map<String, String> body,
                     HttpServletResponse response) throws IOException {
        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        PrintWriter writer = response.getWriter();
        messageService.sendMessage(sessionId, body.get("content"), writer);
    }

    @GetMapping
    public Result<List<ChatMessageResp>> history(@PathVariable Long sessionId,
                                                  @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(messageService.getHistory(sessionId, limit));
    }
}
