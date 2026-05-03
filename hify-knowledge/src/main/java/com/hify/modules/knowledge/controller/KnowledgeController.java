package com.hify.modules.knowledge.controller;

import com.hify.common.util.PageHelper;
import com.hify.common.web.PageResult;
import com.hify.common.web.Result;
import com.hify.modules.knowledge.entity.KnowledgeBasePo;
import com.hify.modules.knowledge.entity.KnowledgeDocumentPo;
import com.hify.modules.knowledge.service.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/knowledge-bases")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeBaseService kbService;

    @GetMapping
    public PageResult<List<KnowledgeBasePo>> list(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(kbService.list(page, pageSize));
    }

    @GetMapping("/{id}")
    public Result<KnowledgeBasePo> get(@PathVariable Long id) {
        return Result.ok(kbService.getById(id));
    }

    @PostMapping
    public Result<KnowledgeBasePo> create(@RequestBody KnowledgeBasePo po) {
        return Result.ok(kbService.create(po));
    }

    @PutMapping("/{id}")
    public Result<KnowledgeBasePo> update(@PathVariable Long id, @RequestBody KnowledgeBasePo po) {
        KnowledgeBasePo kb = kbService.getById(id);
        if (po.getName() != null) kb.setName(po.getName());
        if (po.getDescription() != null) kb.setDescription(po.getDescription());
        kb.setStatus(po.getStatus() != null ? po.getStatus() : kb.getStatus());
        return Result.ok(kbService.update(kb));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        kbService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{kbId}/documents")
    public Result<KnowledgeDocumentPo> upload(@PathVariable Long kbId,
                                               @RequestParam("file") MultipartFile file) throws IOException {
        return Result.ok(kbService.upload(kbId, file));
    }

    @GetMapping("/{kbId}/documents")
    public PageResult<List<KnowledgeDocumentPo>> documents(@PathVariable Long kbId,
                                                            @RequestParam(defaultValue = "1") int page,
                                                            @RequestParam(defaultValue = "20") int pageSize) {
        return PageHelper.toPageResult(kbService.listDocuments(kbId, page, pageSize));
    }

    @DeleteMapping("/{kbId}/documents/{docId}")
    public Result<Void> deleteDocument(@PathVariable Long kbId, @PathVariable Long docId) {
        kbService.deleteDocument(docId);
        return Result.ok();
    }
}
