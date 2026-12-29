package com.vita.agent.agent.trace;

import com.vita.agent.agent.gateway.ModelGateway;
import com.vita.agent.agent.gateway.ModelResult.TokenUsage;
import com.vita.agent.agent.spi.TraceSink;
import com.vita.agent.common.AgentEvent;
import com.vita.agent.common.AgentEventType;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class TracePublisher implements ModelGateway.Listener {
    private final List<TraceSink> sinks;
    private final ThreadLocal<Trace> current = new ThreadLocal<>();

    private static class Trace {
        final String id = UUID.randomUUID().toString();
        final long start = System.nanoTime();
        int calls;
        String promptVersion;
        String modelName;
        long modelStart;
    }

    public TracePublisher(List<TraceSink> sinks) {
        this.sinks = sinks;
    }

    public void open() {
        current.set(new Trace());
    }

    public void clear() {
        current.remove();
    }

    public void publish(AgentEventType type, String node, Map<String, Object> payload, long start) {
        Trace trace = current.get();
        if (trace == null) return; // 允许在独立同步调用中复用工具。
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        var event = new AgentEvent(trace.id, type, node, payload, elapsed, System.currentTimeMillis());
        sinks.forEach(sink -> sink.accept(event));
    }

    public void promptVersion(String version) {
        current.get().promptVersion = version;
    }

    @Override
    public void modelStarted(String modelName) {
        Trace trace = current.get();
        trace.modelName = modelName;
        trace.modelStart = System.nanoTime();
        publish(AgentEventType.thought, "ChatClient", Map.of("llmCalls", ++trace.calls,
                "modelName", modelName, "promptVersion", trace.promptVersion,
                "message", "正在请求模型"), trace.modelStart);
    }

    @Override
    public void onToken(String text) {
        publish(AgentEventType.token, "ChatClient", Map.of("text", text), System.nanoTime());
    }

    @Override
    public void modelCompleted(String modelName, boolean toolRequested) {
        Trace trace = current.get();
        trace.modelName = modelName;
        publish(AgentEventType.thought, "ChatClient", Map.of("modelName", modelName,
                "promptVersion", trace.promptVersion, "message",
                toolRequested ? "模型请求健康档案" : "回答生成完成"), trace.modelStart);
    }

    public void finish(String error) {
        finish(error, null);
    }

    public void finish(String error, TokenUsage usage) {
        Trace trace = current.get();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("llmCalls", trace.calls);
        payload.put("promptVersion", trace.promptVersion);
        payload.put("modelName", trace.modelName);
        payload.put("usage", usage);
        if (error != null) payload.put("message", error);
        publish(error == null ? AgentEventType.done : AgentEventType.error, "end", payload, trace.start);
    }
}
