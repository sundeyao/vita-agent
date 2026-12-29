package com.vita.agent.common;

import java.util.Map;

public record AgentEvent(String traceId, AgentEventType type, String node,
                         Map<String, Object> payload, long durationMs, long timestamp) {}
