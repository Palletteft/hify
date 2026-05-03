package com.hify.modules.model.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.modules.model.dto.ProviderCreateReq;
import com.hify.modules.model.dto.ProviderResp;
import com.hify.modules.model.dto.ProviderUpdateReq;

public interface ProviderService {

    IPage<ProviderResp> list(int page, int pageSize);

    ProviderResp getById(Long id);

    ProviderResp create(ProviderCreateReq req);

    ProviderResp update(Long id, ProviderUpdateReq req);

    void delete(Long id);
}
