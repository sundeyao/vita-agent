package com.vita.agent.agent.gateway;

public interface ModelGateway {
    ModelResult call(ModelRequest request);

    /** 在调用方线程逐段返回文本，流结束后返回完整内容和元数据。 */
    ModelResult stream(ModelRequest request, Listener listener);

    @FunctionalInterface
    interface Listener {
        void onToken(String text);

        default void modelStarted(String modelName) {}
        default void modelCompleted(String modelName, boolean toolRequested) {}
    }

    /** 只允许放入可直接展示的错误提示，底层异常由控制器统一脱敏。 */
    class RequestException extends RuntimeException {
        public RequestException(String message) {
            super(message);
        }
    }
}
