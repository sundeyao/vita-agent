package com.vita.agent.agent.spi;

import com.vita.agent.common.AgentEvent;

public interface TraceSink {
    void accept(AgentEvent event);
}
