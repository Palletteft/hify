package com.hify.modules.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.model.dto.ModelConfigCreateReq;
import com.hify.modules.model.dto.ModelConfigResp;
import com.hify.modules.model.entity.ModelConfigPo;
import com.hify.modules.model.mapper.ModelConfigMapper;
import com.hify.modules.model.service.ModelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ModelConfigServiceImpl implements ModelConfigService {

    private final ModelConfigMapper modelConfigMapper;

    @Override
    @Cacheable(cacheNames = "provider-cache", key = "'models:' + #providerId")
    public List<ModelConfigResp> listByProvider(Long providerId) {
        return modelConfigMapper.selectList(
                new LambdaQueryWrapper<ModelConfigPo>()
                        .eq(ModelConfigPo::getProviderId, providerId)
                        .orderByAsc(ModelConfigPo::getModelId)
        ).stream().map(this::toResp).collect(Collectors.toList());
    }

    @Override
    @Cacheable(cacheNames = "provider-cache", key = "'model:' + #id")
    public ModelConfigResp getById(Long id) {
        return toResp(requireExists(id));
    }

    @Override
    @CacheEvict(cacheNames = "provider-cache", key = "'models:' + #req.providerId")
    public ModelConfigResp create(ModelConfigCreateReq req) {
        ModelConfigPo po = new ModelConfigPo();
        BeanUtils.copyProperties(req, po);
        if (po.getEnabled() == null) {
            po.setEnabled(1);
        }
        modelConfigMapper.insert(po);
        return toResp(po);
    }

    @Override
    @CacheEvict(cacheNames = "provider-cache", key = "'models:' + #id")
    public void delete(Long id) {
        requireExists(id);
        modelConfigMapper.deleteById(id);
    }

    private ModelConfigPo requireExists(Long id) {
        ModelConfigPo po = modelConfigMapper.selectById(id);
        if (po == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "ModelConfig 不存在");
        }
        return po;
    }

    private ModelConfigResp toResp(ModelConfigPo po) {
        ModelConfigResp resp = new ModelConfigResp();
        BeanUtils.copyProperties(po, resp);
        return resp;
    }
}
