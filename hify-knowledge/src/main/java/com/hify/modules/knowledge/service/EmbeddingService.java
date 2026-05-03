package com.hify.modules.knowledge.service;

import com.alibaba.dashscope.embeddings.TextEmbedding;
import com.alibaba.dashscope.embeddings.TextEmbeddingParam;
import com.alibaba.dashscope.embeddings.TextEmbeddingResult;
import com.alibaba.dashscope.exception.ApiException;
import com.alibaba.dashscope.exception.NoApiKeyException;
import com.alibaba.dashscope.utils.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EmbeddingService {

    public double[] embedSingle(String text) {
        return embed(List.of(text)).get(0);
    }

    // text-embedding-v4 outputs 1024-d vectors
    public List<double[]> embed(List<String> texts) {
        try {
            Constants.apiKey = System.getenv().getOrDefault("DASHSCOPE_API_KEY", "sk-eb9c108f4c61453b80c027a737811e45");

            TextEmbeddingParam param = TextEmbeddingParam.builder()
                    .model("text-embedding-v4")
                    .texts(texts)
                    .build();

            TextEmbedding embedding = new TextEmbedding();
            TextEmbeddingResult result = embedding.call(param);

            return result.getOutput().getEmbeddings().stream()
                    .map(e -> e.getEmbedding().stream().mapToDouble(Double::doubleValue).toArray())
                    .collect(Collectors.toList());
        } catch (ApiException | NoApiKeyException e) {
            log.error("Embedding API failed: {}", e.getMessage());
            throw new RuntimeException("向量化失败: " + e.getMessage(), e);
        }
    }
}
