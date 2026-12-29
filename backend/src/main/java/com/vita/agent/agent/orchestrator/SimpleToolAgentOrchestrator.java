package com.vita.agent.agent.orchestrator;

import com.vita.agent.agent.gateway.ModelGateway;
import com.vita.agent.agent.gateway.ModelRequest;
import com.vita.agent.agent.prompt.PromptRegistry;
import com.vita.agent.agent.spi.AgentOrchestrator;
import com.vita.agent.agent.spi.InputGuardrail;
import com.vita.agent.agent.tool.HealthProfileTool;
import com.vita.agent.agent.trace.TracePublisher;
import com.vita.agent.common.AgentEventType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "vita.agent.mode", havingValue = "simple", matchIfMissing = true)
public class SimpleToolAgentOrchestrator implements AgentOrchestrator {
    private static final String TEMPLATE = "health-assistant";
    private static final String VERSION = "v1";

    private final List<InputGuardrail> guards;
    private final ModelGateway gateway;
    private final PromptRegistry prompts;
    private final HealthProfileTool tool;
    private final TracePublisher trace;

    public SimpleToolAgentOrchestrator(List<InputGuardrail> guards, ModelGateway gateway,
                                       PromptRegistry prompts, HealthProfileTool tool, TracePublisher trace) {
        this.guards = guards;
        this.gateway = gateway;
        this.prompts = prompts;
        this.tool = tool;
        this.trace = trace;
    }

    @Override
    public void run(String sessionId, String message) {
        trace.promptVersion(TEMPLATE + "@" + VERSION);
        for (var guard : guards) {
            long start = System.nanoTime();
            var rejection = guard.check(message);
            String node = guard.getClass().getSimpleName();
            trace.publish(AgentEventType.guardrail, node, Map.of("blocked", rejection.isPresent()), start);
            if (rejection.isPresent()) {
                trace.publish(AgentEventType.token, node, Map.of("text", rejection.get()), System.nanoTime());
                trace.finish(null);
                return;
            }
        }

        var prompt = prompts.load(TEMPLATE, VERSION);
        var request = new ModelRequest("default", prompt.content(), message, List.of(tool));
        try {
            var result = gateway.stream(request, trace);
            trace.finish(null, result.usage());
        } catch (ModelGateway.RequestException failure) {
            trace.finish(failure.getMessage());
        }
    }
}
