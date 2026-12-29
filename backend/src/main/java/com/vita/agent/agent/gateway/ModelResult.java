package com.vita.agent.agent.gateway;

/** durationMs 覆盖完整工具往返。任一轮缺失用量时，整体 usage 为 null。 */
public record ModelResult(String content, String modelName, long durationMs, TokenUsage usage) {
    public record TokenUsage(Integer promptTokens, Integer completionTokens, Integer totalTokens) {
        TokenUsage plus(TokenUsage other) {
            return new TokenUsage(sum(promptTokens, other.promptTokens),
                    sum(completionTokens, other.completionTokens), sum(totalTokens, other.totalTokens));
        }

        private static Integer sum(Integer a, Integer b) {
            return a == null || b == null ? null : a + b;
        }
    }
}
