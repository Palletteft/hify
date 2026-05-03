package com.hify.modules.mcp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class McpClientService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build();

    @Data
    public static class ToolInfo {
        private String name;
        private String description;
        private String inputSchema;
    }

    public List<ToolInfo> listTools(String serverUrl) {
        String url = serverUrl.endsWith("/") ? serverUrl + "tools/list" : serverUrl + "/tools/list";
        Request req = new Request.Builder().url(url).build();
        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) throw new RuntimeException("HTTP " + resp.code());
            String body = resp.body() != null ? resp.body().string() : "{}";
            JsonNode root = MAPPER.readTree(body);
            List<ToolInfo> result = new ArrayList<>();
            JsonNode tools = root.has("tools") ? root.get("tools") : root;
            if (tools.isArray()) {
                for (JsonNode t : tools) {
                    ToolInfo info = new ToolInfo();
                    info.setName(t.path("name").asText(t.path("id").asText()));
                    info.setDescription(t.path("description").asText(null));
                    JsonNode schema = t.path("inputSchema");
                    if (!schema.isMissingNode()) {
                        info.setInputSchema(schema.toString());
                    }
                    result.add(info);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("MCP listTools failed: {}", e.getMessage());
            throw new RuntimeException("MCP Server 连接失败: " + e.getMessage());
        }
    }

    public String callTool(String serverUrl, String toolName, Map<String, Object> arguments) {
        String url = serverUrl.endsWith("/") ? serverUrl + "tools/call" : serverUrl + "/tools/call";
        try {
            String body = MAPPER.writeValueAsString(Map.of("name", toolName, "arguments", arguments));
            okhttp3.RequestBody reqBody = okhttp3.RequestBody.create(body, okhttp3.MediaType.parse("application/json"));
            Request req = new Request.Builder().url(url).post(reqBody).build();
            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful()) throw new RuntimeException("HTTP " + resp.code());
                return resp.body() != null ? resp.body().string() : "";
            }
        } catch (Exception e) {
            log.error("MCP callTool {}:{} failed: {}", serverUrl, toolName, e.getMessage());
            throw new RuntimeException("MCP 工具调用失败: " + e.getMessage());
        }
    }
}
