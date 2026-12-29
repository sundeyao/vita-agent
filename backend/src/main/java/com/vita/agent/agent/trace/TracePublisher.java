package com.vita.agent.agent.trace;

import com.vita.agent.agent.spi.TraceSink;
import com.vita.agent.common.AgentEvent;
import com.vita.agent.common.AgentEventType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class TracePublisher {
    private final List<TraceSink> sinks;
    private final ThreadLocal<Trace> current = new ThreadLocal<>();

    private static class Trace {
        final String id = UUID.randomUUID().toString();
        final long start = System.nanoTime();
        int calls;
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
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        var event = new AgentEvent(current.get().id, type, node, payload, elapsed, System.currentTimeMillis());
        sinks.forEach(sink -> sink.accept(event));
    }

    public void modelStarted() {
        publish(AgentEventType.thought, "ChatClient", Map.of("llmCalls", ++current.get().calls,
                "message", "正在请求模型"), System.nanoTime());
    }

    public void finish(String error) {
        Trace trace = current.get();
        if (error == null) {
            publish(AgentEventType.done, "end", Map.of("llmCalls", trace.calls), trace.start);
        } else {
            publish(AgentEventType.error, "end", Map.of("llmCalls", trace.calls, "message", error), trace.start);
        }
    }
}
