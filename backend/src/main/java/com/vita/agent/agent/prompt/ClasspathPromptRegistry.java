package com.vita.agent.agent.prompt;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ClasspathPromptRegistry implements PromptRegistry {
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([\\w.-]+)\\s*}}");
    private final Map<String, String> templates = new ConcurrentHashMap<>();

    @Override
    public PromptTemplateResult load(String name, String version, Map<String, String> variables) {
        if (!name.matches("[a-zA-Z0-9_-]+") || !version.matches("v[0-9]+(?:\\.[0-9]+)*")) {
            throw new IllegalArgumentException("无效的提示词名称或版本");
        }
        String path = "prompts/" + name + "-" + version + ".md";
        // 只缓存原始模板，变量逐请求替换，不缓存用户数据。
        String template = templates.computeIfAbsent(path, this::read);
        String content = VARIABLE.matcher(template).replaceAll(match -> {
            String value = variables.get(match.group(1));
            if (value == null) throw new IllegalArgumentException("缺少提示词变量 " + match.group(1));
            return Matcher.quoteReplacement(value);
        });
        return new PromptTemplateResult(name, version, content);
    }

    private String read(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new UncheckedIOException("无法读取提示词 " + path, failure);
        }
    }
}
