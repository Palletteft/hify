package com.hify.modules.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.common.util.JsonUtil;
import com.hify.common.util.PageHelper;
import com.hify.modules.model.dto.ProviderCreateReq;
import com.hify.modules.model.dto.ProviderResp;
import com.hify.modules.model.dto.ProviderUpdateReq;
import com.hify.modules.model.entity.ProviderPo;
import com.hify.modules.model.mapper.ProviderMapper;
import com.hify.modules.model.service.ProviderService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProviderServiceImpl implements ProviderService {

    private final ProviderMapper providerMapper;

    @Override
    public IPage<ProviderResp> list(int page, int pageSize) {
        return providerMapper.selectPage(
                PageHelper.toPage(page, pageSize),
                new LambdaQueryWrapper<ProviderPo>().orderByAsc(ProviderPo::getDisplayOrder)
        ).convert(this::toResp);
    }

    @Override
    @Cacheable(cacheNames = "provider-cache", key = "#id")
    public ProviderResp getById(Long id) {
        ProviderPo po = requireExists(id);
        return toResp(po);
    }

    @Override
    public ProviderResp create(ProviderCreateReq req) {
        ProviderPo po = new ProviderPo();
        BeanUtils.copyProperties(req, po);
        po.setAuthConfig(buildAuthConfig(req.getType(), req.getApiKey(), req.getBaseUrl()));
        po.setStatus("active");
        if (po.getDisplayOrder() == null) {
            po.setDisplayOrder(0);
        }
        providerMapper.insert(po);
        return toResp(po);
    }

    @Override
    @CacheEvict(cacheNames = "provider-cache", key = "#id")
    public ProviderResp update(Long id, ProviderUpdateReq req) {
        ProviderPo po = requireExists(id);
        BeanUtils.copyProperties(req, po);
        po.setAuthConfig(buildAuthConfig(req.getType(), req.getApiKey(), req.getBaseUrl()));
        providerMapper.updateById(po);
        return toResp(po);
    }

    @Override
    @CacheEvict(cacheNames = "provider-cache", key = "#id")
    public void delete(Long id) {
        requireExists(id);
        java.util.List<String> agents = providerMapper.findDependentAgentNames(id);
        if (!agents.isEmpty()) {
            throw new BizException(ErrorCode.CONFLICT,
                    "无法删除：以下 Agent 正在使用该 Provider 下的模型 — " + String.join("、", agents));
        }
        providerMapper.deleteById(id);
    }

    private ProviderPo requireExists(Long id) {
        ProviderPo po = providerMapper.selectById(id);
        if (po == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "Provider 不存在");
        }
        return po;
    }

    private String buildAuthConfig(String type, String apiKey, String baseUrl) {
        Map<String, String> config = new HashMap<>();
        config.put("apiKey", apiKey != null ? apiKey : "");
        config.put("baseUrl", baseUrl != null ? baseUrl : "");
        switch (type) {
            case "openai", "openai-compatible" -> config.put("auth", "bearer");
            case "claude" -> config.put("auth", "x-api-key");
            case "ollama" -> config.put("auth", "none");
            default -> config.put("auth", "bearer");
        }
        return JsonUtil.toJson(config);
    }

    private ProviderResp toResp(ProviderPo po) {
        ProviderResp resp = new ProviderResp();
        BeanUtils.copyProperties(po, resp);
        return resp;
    }
}
