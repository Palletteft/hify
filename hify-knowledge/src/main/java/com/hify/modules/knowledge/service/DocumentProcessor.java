package com.hify.modules.knowledge.service;

import com.hify.modules.knowledge.entity.KnowledgeDocumentPo;
import com.hify.modules.knowledge.mapper.KnowledgeDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentProcessor {

    private final KnowledgeDocumentMapper documentMapper;
    private final EmbeddingService embeddingService;

    @Qualifier("pgJdbcTemplate")
    private final JdbcTemplate pg;

    public void process(Long docId, int chunkSize, int chunkOverlap, String filePath) {
        KnowledgeDocumentPo doc = documentMapper.selectById(docId);
        if (doc == null) return;

        try {
            doc.setStatus("processing");
            documentMapper.updateById(doc);

            // 1. parse
            String text = parseFile(filePath, doc.getFileType());

            // 2. chunk
            List<String> chunks = chunk(text, chunkSize, chunkOverlap);
            if (chunks.isEmpty()) {
                doc.setChunkCount(0);
                doc.setStatus("completed");
                documentMapper.updateById(doc);
                return;
            }

            // 3. embed
            List<double[]> embeddings = embeddingService.embed(chunks);

            // 4. store in pgvector
            for (int i = 0; i < chunks.size(); i++) {
                pg.update("INSERT INTO t_knowledge_chunk (document_id, content, chunk_index, token_count, embedding) VALUES (?, ?, ?, ?, ?::vector)",
                        docId, chunks.get(i), i, estimateTokens(chunks.get(i)), vectorString(embeddings.get(i)));
            }

            doc.setChunkCount(chunks.size());
            doc.setStatus("completed");
            documentMapper.updateById(doc);
            log.info("Document {} processed: {} chunks stored with embeddings", docId, chunks.size());
        } catch (Exception e) {
            log.error("Process document {} failed", docId, e);
            doc.setStatus("error");
            doc.setErrorMsg(e.getMessage().substring(0, Math.min(e.getMessage().length(), 500)));
            documentMapper.updateById(doc);
        }
    }

    public List<String> searchSimilar(double[] queryVec, int topK, double minSimilarity) {
        double maxDist = 1.0 - minSimilarity;
        String sql = "SELECT content, embedding <=> ?::vector AS dist FROM t_knowledge_chunk WHERE embedding IS NOT NULL ORDER BY dist LIMIT ?";
        return pg.query(sql,
                (rs, i) -> {
                    double d = rs.getDouble("dist");
                    return d <= maxDist ? rs.getString("content") : null;
                },
                vectorString(queryVec), topK)
                .stream().filter(s -> s != null).toList();
    }

    private String vectorString(double[] vec) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vec.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vec[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    private int estimateTokens(String text) {
        return (int) Math.ceil(text.length() * 0.5);
    }

    String parseFile(String filePath, String fileType) throws IOException {
        return switch (fileType) {
            case "pdf" -> parsePdf(filePath);
            case "txt", "md" -> Files.readString(new File(filePath).toPath());
            default -> throw new IllegalArgumentException("不支持的文件类型: " + fileType);
        };
    }

    private String parsePdf(String filePath) throws IOException {
        try (var doc = Loader.loadPDF(new File(filePath))) {
            var stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(doc);
        }
    }

    List<String> chunk(String text, int size, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) return chunks;

        String[] paragraphs = text.split("\n\n+");
        StringBuilder buf = new StringBuilder();

        for (String p : paragraphs) {
            String clean = p.strip();
            if (clean.isEmpty()) continue;

            if (buf.length() + clean.length() > size && buf.length() > 0) {
                chunks.add(buf.toString().strip());
                if (buf.length() > overlap) {
                    buf = new StringBuilder(buf.substring(buf.length() - overlap));
                } else {
                    buf = new StringBuilder();
                }
            }
            if (buf.length() > 0) buf.append("\n\n");
            buf.append(clean);
        }
        if (!buf.isEmpty()) chunks.add(buf.toString().strip());

        return chunks;
    }
}
