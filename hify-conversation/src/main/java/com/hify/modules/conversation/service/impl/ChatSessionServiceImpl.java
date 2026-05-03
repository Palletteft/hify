package com.hify.modules.conversation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.conversation.dto.ChatSessionCreateReq;
import com.hify.modules.conversation.dto.ChatSessionResp;
import com.hify.modules.conversation.entity.ChatMessagePo;
import com.hify.modules.conversation.entity.ChatSessionPo;
import com.hify.modules.conversation.mapper.ChatMessageMapper;
import com.hify.modules.conversation.mapper.ChatSessionMapper;
import com.hify.modules.conversation.service.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ChatSessionServiceImpl implements ChatSessionService {

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;

    @Override
    public ChatSessionResp create(ChatSessionCreateReq req) {
        ChatSessionPo po = new ChatSessionPo();
        BeanUtils.copyProperties(req, po);
        if (po.getTitle() == null) {
            po.setTitle("新对话");
        }
        if (po.getStatus() == null) {
            po.setStatus("active");
        }
        sessionMapper.insert(po);
        return toResp(po);
    }

    @Override
    public ChatSessionResp getById(Long id) {
        ChatSessionPo po = sessionMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        return toResp(po);
    }

    @Override
    public IPage<ChatSessionResp> list(int page, int pageSize) {
        return sessionMapper.selectPage(Page.of(page, pageSize),
                new LambdaQueryWrapper<ChatSessionPo>()
                        .orderByDesc(ChatSessionPo::getUpdatedAt)
        ).convert(this::toResp);
    }

    @Override
    public void close(Long id) {
        ChatSessionPo po = sessionMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        po.setStatus("closed");
        sessionMapper.updateById(po);
    }

    @Override
    public void delete(Long id) {
        ChatSessionPo po = sessionMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        sessionMapper.deleteById(id);
        messageMapper.delete(new LambdaQueryWrapper<ChatMessagePo>()
                .eq(ChatMessagePo::getSessionId, id));
    }

    private ChatSessionResp toResp(ChatSessionPo po) {
        ChatSessionResp resp = new ChatSessionResp();
        BeanUtils.copyProperties(po, resp);
        resp.setMessageCount(messageMapper.selectCount(
                new LambdaQueryWrapper<ChatMessagePo>()
                        .eq(ChatMessagePo::getSessionId, po.getId())));
        return resp;
    }
}
