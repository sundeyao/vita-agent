package com.vita.agent.agent.gateway;

import java.util.List;

public record ModelRequest(String modelAlias, String systemPrompt, String userMessage, List<Object> tools) {
    public ModelRequest {
        modelAlias = modelAlias == null || modelAlias.isBlank() ? "default" : modelAlias;
        tools = tools == null ? List.of() : List.copyOf(tools);
    }
}
