package com.hify.modules.model.controller;

import com.hify.common.web.Result;
import com.hify.modules.model.dto.ModelConfigCreateReq;
import com.hify.modules.model.dto.ModelConfigResp;
import com.hify.modules.model.service.ModelConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/model-configs")
@RequiredArgsConstructor
public class ModelConfigController {

    private final ModelConfigService modelConfigService;

    @GetMapping
    public Result<List<ModelConfigResp>> list(@RequestParam Long providerId) {
        return Result.ok(modelConfigService.listByProvider(providerId));
    }

    @GetMapping("/{id}")
    public Result<ModelConfigResp> get(@PathVariable Long id) {
        return Result.ok(modelConfigService.getById(id));
    }

    @PostMapping
    public Result<ModelConfigResp> create(@Valid @RequestBody ModelConfigCreateReq req) {
        return Result.ok(modelConfigService.create(req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        modelConfigService.delete(id);
        return Result.ok();
    }
}
