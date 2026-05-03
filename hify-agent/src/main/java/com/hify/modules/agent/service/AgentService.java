package com.hify.modules.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.modules.agent.dto.AgentCreateReq;
import com.hify.modules.agent.dto.AgentResp;
import com.hify.modules.agent.dto.AgentUpdateReq;

public interface AgentService {

    IPage<AgentResp> list(int page, int pageSize);

    AgentResp getById(Long id);

    AgentResp create(AgentCreateReq req);

    AgentResp update(Long id, AgentUpdateReq req);

    void delete(Long id);
}
