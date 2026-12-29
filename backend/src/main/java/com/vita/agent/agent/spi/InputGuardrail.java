package com.vita.agent.agent.spi;

import java.util.Optional;

public interface InputGuardrail {
    /** 空值放行，否则直接向用户返回提示。 */
    Optional<String> check(String message);
}
