package com.vita.agent;

import com.vita.agent.agent.prompt.ClasspathPromptRegistry;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromptRegistryTest {
    private final ClasspathPromptRegistry prompts = new ClasspathPromptRegistry();

    @Test
    void cachedTemplateDoesNotRetainOrReinterpretReplacements() {
        String value = "$1\\{{key}}";
        var first = prompts.load("example", "v1", Map.of("key", value));
        assertThat(first.content().strip()).isEqualTo(value + " / " + value);
        assertThat(first.promptVersion()).isEqualTo("example@v1");
        var second = prompts.load("example", "v1", Map.of("key", "乙"));
        assertThat(second.content().strip()).isEqualTo("乙 / 乙");
    }

    @Test
    void rejectsInvalidPathsAndMissingValues() {
        assertThatThrownBy(() -> prompts.load("../example", "v1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> prompts.load("example", "v1")).isInstanceOf(IllegalArgumentException.class);
    }
}
