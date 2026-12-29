package com.vita.agent.context;

public final class UserContext {
    public record Identity(long userId, String role) {}

    private static final ThreadLocal<Identity> CURRENT = new ThreadLocal<>();

    private UserContext() {}

    public static Identity current() {
        Identity identity = CURRENT.get();
        if (identity == null) {
            throw new IllegalStateException("缺少当前用户上下文");
        }
        return identity;
    }

    public static void bind(Identity identity) {
        CURRENT.set(identity);
    }

    public static void clear() {
        CURRENT.remove();
    }
}
