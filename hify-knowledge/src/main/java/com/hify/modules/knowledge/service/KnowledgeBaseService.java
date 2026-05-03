package com.hify.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hify.common.exception.BizException;
import com.hify.common.exception.ErrorCode;
import com.hify.modules.knowledge.entity.KnowledgeBasePo;
import com.hify.modules.knowledge.entity.KnowledgeDocumentPo;
import com.hify.modules.knowledge.mapper.KnowledgeBaseMapper;
import com.hify.modules.knowledge.mapper.KnowledgeDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseService {

    private final KnowledgeBaseMapper kbMapper;
    private final KnowledgeDocumentMapper docMapper;
    private final DocumentProcessor processor;

    public IPage<KnowledgeBasePo> list(int page, int size) {
        return kbMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<KnowledgeBasePo>().orderByDesc(KnowledgeBasePo::getCreatedAt));
    }

    public KnowledgeBasePo getById(Long id) {
        KnowledgeBasePo po = kbMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "知识库不存在");
        return po;
    }

    public KnowledgeBasePo update(KnowledgeBasePo po) {
        kbMapper.updateById(po);
        return kbMapper.selectById(po.getId());
    }

    public KnowledgeBasePo create(KnowledgeBasePo po) {
        if (po.getChunkSize() == null) po.setChunkSize(500);
        if (po.getChunkOverlap() == null) po.setChunkOverlap(50);
        if (po.getEmbeddingModel() == null) po.setEmbeddingModel("text-embedding-3-small");
        po.setStatus("active");
        kbMapper.insert(po);
        return po;
    }

    public void delete(Long id) {
        KnowledgeBasePo po = kbMapper.selectById(id);
        if (po == null) throw new BizException(ErrorCode.NOT_FOUND, "知识库不存在");
        // check for agents using this knowledge base
        kbMapper.deleteById(id);
        // also delete docs
        docMapper.delete(new LambdaQueryWrapper<KnowledgeDocumentPo>()
                .eq(KnowledgeDocumentPo::getKnowledgeBaseId, id));
    }

    public KnowledgeDocumentPo upload(Long kbId, MultipartFile file) throws IOException {
        KnowledgeBasePo kb = kbMapper.selectById(kbId);
        if (kb == null) throw new BizException(ErrorCode.NOT_FOUND, "知识库不存在");

        // save file
        Path dir = Path.of(System.getProperty("user.dir"), "data", "knowledge", kbId.toString());
        Files.createDirectories(dir);
        String storedName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path target = dir.resolve(storedName);
        file.transferTo(target.toFile());

        // determine type (fix Tomcat encoding: ISO-8859-1 → UTF-8)
        String name = file.getOriginalFilename();
        if (name != null) {
            try { name = new String(name.getBytes("ISO-8859-1"), "UTF-8"); }
            catch (Exception ignored) {}
        }
        String type = "txt";
        if (name != null) {
            String lower = name.toLowerCase();
            if (lower.endsWith(".pdf")) type = "pdf";
            else if (lower.endsWith(".md")) type = "md";
        }

        // create record
        KnowledgeDocumentPo doc = new KnowledgeDocumentPo();
        doc.setKnowledgeBaseId(kbId);
        doc.setFileName(file.getOriginalFilename());
        doc.setFileType(type);
        doc.setFileSize(file.getSize());
        doc.setFilePath(target.toString());
        doc.setStatus("uploading");
        docMapper.insert(doc);

        // process async
        new Thread(() -> processor.process(doc.getId(), kb.getChunkSize(), kb.getChunkOverlap(), target.toString())).start();

        return doc;
    }

    public void deleteDocument(Long docId) {
        docMapper.deleteById(docId);
    }

    public IPage<KnowledgeDocumentPo> listDocuments(Long kbId, int page, int size) {
        return docMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<KnowledgeDocumentPo>()
                        .eq(KnowledgeDocumentPo::getKnowledgeBaseId, kbId)
                        .orderByDesc(KnowledgeDocumentPo::getCreatedAt));
    }
}
