package com.vita.agent.agent.tool;

import com.vita.agent.agent.trace.TracePublisher;
import com.vita.agent.common.AgentEventType;
import com.vita.agent.domain.HealthStateService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class HealthProfileTool {
    private static final String NAME = "getCurrentUserHealthSnapshot";
    private final HealthStateService health;
    private final TracePublisher trace;

    public HealthProfileTool(HealthStateService health, TracePublisher trace) {
        this.health = health;
        this.trace = trace;
    }

    @Tool(description = "获取当前用户本人的档案、忌口、体检指标、今日累计热量与盐摄入量。无参数。")
    public HealthStateService.Snapshot getCurrentUserHealthSnapshot() {
        trace.publish(AgentEventType.tool_call, NAME, Map.of("arguments", Map.of()), System.nanoTime());
        long start = System.nanoTime();
        // 聚合服务只接受上下文身份，不提供按传入 ID 查询的方法。
        var snapshot = health.currentSnapshot();
        trace.publish(AgentEventType.tool_result, NAME, Map.of("result", snapshot), start);
        return snapshot;
    }
}
