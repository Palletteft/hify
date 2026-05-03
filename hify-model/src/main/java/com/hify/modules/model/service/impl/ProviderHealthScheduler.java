package com.hify.modules.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hify.modules.model.entity.ProviderPo;
import com.hify.modules.model.mapper.ProviderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProviderHealthScheduler {

    private final ProviderMapper providerMapper;
    private final ProviderConnectivityService connectivityService;

    @Scheduled(fixedDelay = 300_000)  // 5 分钟
    public void probeAllActive() {
        List<ProviderPo> providers = providerMapper.selectList(
                new LambdaQueryWrapper<ProviderPo>()
                        .eq(ProviderPo::getStatus, "active")
                        .or()
                        .eq(ProviderPo::getStatus, "error"));

        log.info("[健康探测] 开始探测 {} 个 Provider", providers.size());
        for (ProviderPo po : providers) {
            try {
                connectivityService.test(po.getId());
            } catch (Exception e) {
                log.error("[健康探测] Provider({}) 探测异常: {}", po.getName(), e.getMessage());
            }
        }
        log.info("[健康探测] 完成");
    }
}
