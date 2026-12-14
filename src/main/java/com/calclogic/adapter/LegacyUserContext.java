package com.calclogic.adapter;

/**
 * Request-scoped ThreadLocal holder for the current authenticated CalcLogic user login.
 * Bound and cleared by {@link KernelContextInterceptor} on every Spring MVC request.
 */
public final class LegacyUserContext {

    private static final String DEFAULT_USER = "AdminTeoremas";
    private static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<String>();

    private LegacyUserContext() {
    }

    public static void set(String userLogin) {
        if (userLogin == null || userLogin.trim().isEmpty()) {
            CURRENT_USER.remove();
        } else {
            CURRENT_USER.set(userLogin);
        }
    }

    public static String get() {
        String u = CURRENT_USER.get();
        return (u != null && !u.isEmpty()) ? u : DEFAULT_USER;
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
