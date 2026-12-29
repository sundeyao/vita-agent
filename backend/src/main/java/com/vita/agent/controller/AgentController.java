package com.vita.agent.controller;

import com.vita.agent.agent.spi.AgentOrchestrator;
import com.vita.agent.agent.trace.SseTraceSink;
import com.vita.agent.agent.trace.TracePublisher;
import com.vita.agent.context.UserContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.UncheckedIOException;

@RestController
public class AgentController {
    public record ChatRequest(@NotBlank @Size(max = 128) String sessionId,
                              @NotBlank @Size(max = 4000) String message,
                              String imageBase64) {}

    private final AgentOrchestrator agent;
    private final TracePublisher trace;
    private final SseTraceSink sse;

    public AgentController(AgentOrchestrator agent, TracePublisher trace, SseTraceSink sse) {
        this.agent = agent;
        this.trace = trace;
        this.sse = sse;
    }

    @PostMapping(value = "/api/agent/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> chat(@Valid @RequestBody ChatRequest request) {
        var identity = UserContext.current();
        return ResponseEntity.ok().contentType(MediaType.TEXT_EVENT_STREAM)
                .header("Cache-Control", "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(output -> {
                    try {
                        UserContext.bind(identity);
                        sse.bind(output);
                        trace.open();
                        agent.run(request.sessionId(), request.message());
                    } catch (UncheckedIOException disconnected) {
                        throw disconnected.getCause();
                    } catch (RuntimeException failure) {
                        trace.finish("请求未完成，请检查百炼配置、网络与数据库连接。");
                    } finally {
                        trace.clear();
                        sse.clear();
                        UserContext.clear();
                    }
                });
    }
}
