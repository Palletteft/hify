package com.hify.modules.model.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hify.common.util.JsonUtil;
import com.hify.modules.model.entity.ModelConfigPo;
import com.hify.modules.model.entity.ProviderPo;
import com.hify.modules.model.mapper.ModelConfigMapper;
import com.hify.modules.model.mapper.ProviderMapper;
import com.hify.modules.model.service.ConnectivityTestResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderConnectivityService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    private final ProviderMapper providerMapper;
    private final ModelConfigMapper modelConfigMapper;

    public ConnectivityTestResult test(Long providerId) {
        ProviderPo po = providerMapper.selectById(providerId);
        if (po == null) {
            return ConnectivityTestResult.fail("Provider 不存在");
        }

        @SuppressWarnings("unchecked")
        Map<String, String> auth = JsonUtil.fromJson(po.getAuthConfig(), Map.class);
        String baseUrl = auth.getOrDefault("baseUrl", "");
        String apiKey = auth.getOrDefault("apiKey", "");
        String type = po.getType();

        ConnectivityTestResult result;
        List<String> modelIds = new ArrayList<>();
        try {
            modelIds = switch (type) {
                case "openai", "openai-compatible" -> testOpenAi(baseUrl, apiKey);
                case "claude" -> testClaude(baseUrl, apiKey);
                case "ollama" -> testOllama(baseUrl);
                default -> throw new IllegalArgumentException("未知的 Provider 类型: " + type);
            };
            int synced = syncModels(po.getId(), modelIds);
            result = ConnectivityTestResult.ok(0, modelIds.size(), synced, modelIds);
        } catch (Exception e) {
            result = ConnectivityTestResult.fail(e.getMessage());
        }

        po.setLastHealthAt(LocalDateTime.now());
        po.setLastHealthMs((int) result.getLatencyMs());
        po.setLastHealthErr(result.getErrorMessage());
        po.setStatus(result.isSuccess() ? "active" : "error");
        providerMapper.updateById(po);

        return result;
    }

    private int syncModels(Long providerId, List<String> modelIds) {
        int synced = 0;
        for (String modelId : modelIds) {
            Long count = modelConfigMapper.selectCount(
                    new LambdaQueryWrapper<ModelConfigPo>()
                            .eq(ModelConfigPo::getProviderId, providerId)
                            .eq(ModelConfigPo::getModelId, modelId));
            if (count == 0) {
                ModelConfigPo po = new ModelConfigPo();
                po.setProviderId(providerId);
                po.setModelId(modelId);
                po.setDisplayName(modelId);
                po.setEnabled(1);
                po.setIsDefault(0);
                modelConfigMapper.insert(po);
                synced++;
                log.info("[同步模型] provider={} model={}", providerId, modelId);
            }
        }
        return synced;
    }

    private List<String> testOpenAi(String baseUrl, String apiKey) throws Exception {
        String url = baseUrl + "/models";
        Request req = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + apiKey)
                .build();

        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                throw new RuntimeException("HTTP " + resp.code());
            }
            return extractModelsFromOpenAi(resp.body() != null ? resp.body().string() : "{}");
        }
    }

    private List<String> testClaude(String baseUrl, String apiKey) throws Exception {
        String url = baseUrl + "/models";
        Request req = new Request.Builder()
                .url(url)
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .build();

        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                throw new RuntimeException("HTTP " + resp.code());
            }
            return extractModelsFromOpenAi(resp.body() != null ? resp.body().string() : "{}");
        }
    }

    private List<String> testOllama(String baseUrl) throws Exception {
        String ollamaBase = baseUrl.replaceAll("/v1/?$", "");
        String url = ollamaBase + "/api/tags";
        Request req = new Request.Builder().url(url).build();

        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                throw new RuntimeException("HTTP " + resp.code());
            }
            String body = resp.body() != null ? resp.body().string() : "{}";
            JsonNode root = MAPPER.readTree(body);
            List<String> modelIds = new ArrayList<>();
            if (root.has("models")) {
                for (JsonNode m : root.get("models")) {
                    if (m.has("name")) modelIds.add(m.get("name").asText());
                }
            }
            return modelIds;
        }
    }

    private List<String> extractModelsFromOpenAi(String body) throws Exception {
        List<String> ids = new ArrayList<>();
        JsonNode root = MAPPER.readTree(body);
        if (root.has("data")) {
            for (JsonNode m : root.get("data")) {
                if (m.has("id")) ids.add(m.get("id").asText());
            }
        }
        return ids;
    }
}
