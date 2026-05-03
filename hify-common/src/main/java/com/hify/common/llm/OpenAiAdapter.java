package com.hify.common.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hify.common.http.LlmHttpClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Slf4j
@RequiredArgsConstructor
public class OpenAiAdapter implements ProviderAdapter {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final LlmHttpClient client;
    private final String apiKey;
    private final String baseUrl;

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            Map<String, String> headers = Map.of("Authorization", "Bearer " + apiKey);
            String body = buildBody(request, false);
            String resp = client.post(baseUrl + "/chat/completions", headers, body);
            return parseResponse(resp);
        } catch (Exception e) {
            log.error("chat error: {}", e.getMessage());
            return ChatResponse.error(e.getMessage());
        }
    }

    @Override
    public ChatResponse streamChat(ChatRequest request, Consumer<String> onChunk) {
        try {
            Map<String, String> headers = Map.of("Authorization", "Bearer " + apiKey);
            String body = buildBody(request, true);
            CompletableFuture<ChatResponse> future = new CompletableFuture<>();
            StringBuilder fullContent = new StringBuilder();
            client.stream(baseUrl + "/chat/completions", headers, body, line -> {
                if (line.startsWith("data: ")) {
                    String json = line.substring(6);
                    if ("[DONE]".equals(json.trim())) {
                        future.complete(new ChatResponse(fullContent.toString(), "stop", 0));
                        return;
                    }
                    try {
                        String delta = extractDelta(json);
                        if (delta != null && !delta.isEmpty()) {
                            fullContent.append(delta);
                            onChunk.accept(delta);
                        }
                    } catch (JsonProcessingException e) {
                        log.warn("Parse SSE line failed: {}", e.getMessage());
                    }
                }
            });
            return future.join();
        } catch (Exception e) {
            log.error("streamChat error: {}", e.getMessage());
            return ChatResponse.error(e.getMessage());
        }
    }

    // ---- internal ----

    private String buildBody(ChatRequest req, boolean stream) throws JsonProcessingException {
        ObjectNode body = MAPPER.createObjectNode();
        body.put("model", req.getModelId());
        body.put("stream", stream);
        if (req.getTemperature() != null) body.put("temperature", req.getTemperature());
        if (req.getMaxTokens() != null) body.put("max_tokens", req.getMaxTokens());

        // tools
        if (req.getTools() != null && !req.getTools().isEmpty()) {
            ArrayNode toolsArr = body.putArray("tools");
            for (ChatRequest.ToolDef t : req.getTools()) {
                ObjectNode tool = toolsArr.addObject();
                tool.put("type", "function");
                ObjectNode func = tool.putObject("function");
                func.put("name", t.getName());
                if (t.getDescription() != null) func.put("description", t.getDescription());
                if (t.getParameters() != null) func.set("parameters", MAPPER.valueToTree(t.getParameters()));
            }
        }

        ArrayNode msgs = body.putArray("messages");
        for (ChatMessage m : req.getMessages()) {
            ObjectNode msg = msgs.addObject();
            msg.put("role", m.getRole());
            if (m.getContent() != null) msg.put("content", m.getContent());
            if (m.getToolCallId() != null) msg.put("tool_call_id", m.getToolCallId());
        }
        return MAPPER.writeValueAsString(body);
    }

    private ChatResponse parseResponse(String body) throws JsonProcessingException {
        JsonNode root = MAPPER.readTree(body);
        JsonNode choice = root.path("choices").get(0);
        String content = choice.path("message").path("content").asText();
        String finish = choice.path("finish_reason").asText("stop");
        int tokens = root.path("usage").path("completion_tokens").asInt(0);

        // parse tool_calls
        List<ChatResponse.ToolCall> toolCalls = new ArrayList<>();
        JsonNode tcArr = choice.path("message").path("tool_calls");
        if (tcArr.isArray()) {
            for (JsonNode tc : tcArr) {
                String id = tc.path("id").asText();
                String name = tc.path("function").path("name").asText();
                Map<String, Object> args = new HashMap<>();
                String argsStr = tc.path("function").path("arguments").asText();
                if (!argsStr.isEmpty()) {
                    try { args = MAPPER.readValue(argsStr, Map.class); } catch (Exception ignored) {}
                }
                toolCalls.add(new ChatResponse.ToolCall(id, name, args));
            }
        }
        return new ChatResponse(content, finish, tokens, toolCalls.isEmpty() ? null : toolCalls);
    }

    private String extractDelta(String sseJson) throws JsonProcessingException {
        JsonNode root = MAPPER.readTree(sseJson);
        JsonNode delta = root.path("choices").get(0).path("delta").path("content");
        if (delta.isMissingNode() || delta.isNull()) return null;
        String text = delta.asText();
        return text.isEmpty() ? null : text;
    }
}
