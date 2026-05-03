package com.hify.modules.model.service;

import com.hify.modules.model.dto.ModelConfigCreateReq;
import com.hify.modules.model.dto.ModelConfigResp;

import java.util.List;

public interface ModelConfigService {

    List<ModelConfigResp> listByProvider(Long providerId);

    ModelConfigResp getById(Long id);

    ModelConfigResp create(ModelConfigCreateReq req);

    void delete(Long id);
}
