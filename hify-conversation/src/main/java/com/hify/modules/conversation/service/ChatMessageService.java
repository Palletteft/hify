package com.hify.modules.conversation.service;

import com.hify.modules.conversation.dto.ChatMessageResp;

import java.io.PrintWriter;
import java.util.List;

public interface ChatMessageService {

    void sendMessage(Long sessionId, String content, PrintWriter writer);

    List<ChatMessageResp> getHistory(Long sessionId, int limit);
}
