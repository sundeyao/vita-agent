package com.vita.agent.agent.prompt;

public record PromptTemplateResult(String name, String version, String content) {
    public String promptVersion() {
        return name + "@" + version;
    }
}
