package com.hify.common.llm;

import java.util.function.Consumer;

public interface ProviderAdapter {

    ChatResponse chat(ChatRequest request);

    ChatResponse streamChat(ChatRequest request, Consumer<String> onChunk);
}
