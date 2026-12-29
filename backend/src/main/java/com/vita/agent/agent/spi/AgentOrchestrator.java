package com.vita.agent.agent.spi;

public interface AgentOrchestrator {
    void run(String sessionId, String message);
}
