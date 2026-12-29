package com.vita.agent.agent.trace;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vita.agent.agent.spi.TraceSink;
import com.vita.agent.common.AgentEvent;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

@Component
public class SseTraceSink implements TraceSink {
    private final ThreadLocal<OutputStream> output = new ThreadLocal<>();
    private final ObjectMapper json;

    public SseTraceSink(ObjectMapper json) {
        this.json = json;
    }

    public void bind(OutputStream stream) {
        output.set(stream);
    }

    public void clear() {
        output.remove();
    }

    @Override
    public void accept(AgentEvent event) {
        OutputStream stream = output.get();
        if (stream == null) return; // 同步网关调用可能没有 HTTP 响应流。
        try {
            stream.write(("data: " + json.writeValueAsString(event) + "\n\n").getBytes(StandardCharsets.UTF_8));
            stream.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
