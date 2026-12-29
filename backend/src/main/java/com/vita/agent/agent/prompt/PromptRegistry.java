package com.vita.agent.agent.prompt;

import java.util.Map;

public interface PromptRegistry {
    default PromptTemplateResult load(String name, String version) {
        return load(name, version, Map.of());
    }

    PromptTemplateResult load(String name, String version, Map<String, String> variables);
}
