package com.vita.agent.agent.gateway;

import com.vita.agent.agent.gateway.ModelResult.TokenUsage;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.EmptyUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Component
@EnableConfigurationProperties(DashScopeModelGateway.Routing.class)
public class DashScopeModelGateway implements ModelGateway {
    @ConfigurationProperties("vita.agent")
    public record Routing(Map<String, String> models) {}

    private final ChatClient client;
    private final ToolCallingManager manager;
    private final Routing routing;
    private final boolean configured;

    public DashScopeModelGateway(ChatClient.Builder builder, ToolCallingManager manager, Routing routing,
                                 @Value("${spring.ai.openai.api-key}") String key) {
        this.client = builder.build();
        this.manager = manager;
        this.routing = routing;
        this.configured = !key.isBlank() && !key.equals("unconfigured") && !key.equals("DASHSCOPE_API_KEY");
    }

    @Override
    public ModelResult call(ModelRequest request) {
        return execute(request, false, text -> {});
    }

    @Override
    public ModelResult stream(ModelRequest request, Listener listener) {
        return execute(request, true, listener);
    }

    private ModelResult execute(ModelRequest request, boolean streaming, Listener listener) {
        if (!configured) {
            throw new RequestException("尚未配置百炼密钥。请在 application-local.yml 中填写 DASHSCOPE_API_KEY 并重启后端。");
        }
        String model = routing.models().get(request.modelAlias());
        if (model == null || model.isBlank()) throw new RequestException("模型别名未配置。");

        var builder = OpenAiChatOptions.builder().model(model).internalToolExecutionEnabled(false);
        if (streaming) builder.streamUsage(true);
        if (!request.tools().isEmpty()) builder.toolCallbacks(ToolCallbacks.from(request.tools().toArray()));
        var options = builder.build();
        var prompt = new Prompt(List.of(new SystemMessage(request.systemPrompt()),
                new UserMessage(request.userMessage())), options);

        long start = System.nanoTime();
        var content = new StringBuilder();
        TokenUsage total = null;
        for (int round = 0; round < 2; round++) {
            listener.modelStarted(model);
            String actualModel = model;
            TokenUsage usage = null;
            ChatResponse toolRequest = null;
            int previousLength = content.length();
            try (var responses = responses(prompt, streaming)) {
                var iterator = responses.iterator();
                while (iterator.hasNext()) {
                    var chunk = iterator.next();
                    var metadata = chunk.getMetadata();
                    if (metadata.getModel() != null && !metadata.getModel().isBlank()) {
                        actualModel = metadata.getModel();
                    }
                    // 用量可能单独出现在最后一个空 choices 分片，也可能被 SDK 重复传递。
                    var reported = metadata.getUsage();
                    if (reported != null && !(reported instanceof EmptyUsage)) {
                        usage = new TokenUsage(reported.getPromptTokens(), reported.getCompletionTokens(),
                                reported.getTotalTokens());
                    }
                    if (chunk.hasToolCalls()) {
                        toolRequest = chunk;
                    } else if (chunk.getResult() != null) {
                        String text = chunk.getResult().getOutput().getText();
                        if (text != null && !text.isEmpty()) {
                            content.append(text);
                            listener.onToken(text);
                        }
                    }
                }
            }
            listener.modelCompleted(actualModel, toolRequest != null);
            if (round == 0) total = usage;
            else total = total == null || usage == null ? null : total.plus(usage);

            if (toolRequest == null) {
                if (content.length() == previousLength) throw new RequestException("模型未返回内容，请重试。");
                long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                return new ModelResult(content.toString(), actualModel, elapsed, total);
            }
            if (round == 1 || toolRequest.getResult().getOutput().getToolCalls().size() != 1) break;
            // 在调用方工作线程上执行工具，保留 UserContext 和 Trace，避免 Reactor 线程切换。
            var result = manager.executeToolCalls(prompt, toolRequest);
            prompt = new Prompt(result.conversationHistory(), options);
        }
        throw new RequestException("工具请求次数超出限制，请换一种方式提问。");
    }

    private Stream<ChatResponse> responses(Prompt prompt, boolean streaming) {
        var request = client.prompt(prompt);
        return streaming
                ? request.stream().chatResponse().timeout(Duration.ofSeconds(45)).toStream()
                : Stream.ofNullable(request.call().chatResponse());
    }
}
