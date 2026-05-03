package com.hify.modules.model.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.model.dto.ProviderCreateReq;
import com.hify.modules.model.dto.ProviderResp;
import com.hify.modules.model.dto.ProviderUpdateReq;
import com.hify.modules.model.service.ConnectivityTestResult;
import com.hify.modules.model.service.ProviderService;
import com.hify.modules.model.service.impl.ProviderConnectivityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/providers")
@RequiredArgsConstructor
public class ProviderController {

    private final ProviderService providerService;
    private final ProviderConnectivityService connectivityService;

    @GetMapping
    public PageResult<List<ProviderResp>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(providerService.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<ProviderResp> get(@PathVariable Long id) {
        return Result.ok(providerService.getById(id));
    }

    @PostMapping
    public Result<ProviderResp> create(@Valid @RequestBody ProviderCreateReq req) {
        return Result.ok(providerService.create(req));
    }

    @PutMapping("/{id}")
    public Result<ProviderResp> update(@PathVariable Long id,
                                       @Valid @RequestBody ProviderUpdateReq req) {
        return Result.ok(providerService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        providerService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/test")
    public Result<ConnectivityTestResult> test(@PathVariable Long id) {
        return Result.ok(connectivityService.test(id));
    }
}
