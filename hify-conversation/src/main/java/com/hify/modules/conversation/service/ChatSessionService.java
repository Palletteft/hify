package com.hify.modules.conversation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.modules.conversation.dto.ChatSessionCreateReq;
import com.hify.modules.conversation.dto.ChatSessionResp;

public interface ChatSessionService {

    ChatSessionResp create(ChatSessionCreateReq req);

    ChatSessionResp getById(Long id);

    IPage<ChatSessionResp> list(int page, int pageSize);

    void close(Long id);

    void delete(Long id);
}
