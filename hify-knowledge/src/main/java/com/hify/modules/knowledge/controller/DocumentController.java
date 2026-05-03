package com.hify.modules.knowledge.controller;

import com.hify.common.web.Result;
import com.hify.modules.knowledge.entity.KnowledgeDocumentPo;
import com.hify.modules.knowledge.mapper.KnowledgeDocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final KnowledgeDocumentMapper docMapper;

    @Qualifier("pgJdbcTemplate")
    private final JdbcTemplate pg;

    @GetMapping("/{id}")
    public Result<KnowledgeDocumentPo> get(@PathVariable Long id) {
        return Result.ok(docMapper.selectById(id));
    }

    @GetMapping("/{id}/chunks")
    public Result<List<Map<String, Object>>> chunks(@PathVariable Long id) {
        String sql = "SELECT chunk_index, content FROM t_knowledge_chunk WHERE document_id = ? ORDER BY chunk_index";
        List<Map<String, Object>> list = pg.queryForList(sql, id);
        return Result.ok(list);
    }
}
