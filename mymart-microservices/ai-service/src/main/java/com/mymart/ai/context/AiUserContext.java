package com.mymart.ai.context;

/**
 * Per-request context for the authenticated user talking to the AI assistant.
 * Populated by {@code AiController} from the Spring Security context and the
 * incoming JWT, then consumed by AI tools and the JWT-forwarding Feign
 * interceptor so downstream services enforce their own authorization.
 */
public final class AiUserContext {

    private static final ThreadLocal<AiUserContext> CURRENT = new ThreadLocal<>();

    private final Long userId;
    private final String role;
    private final String jwtToken;

    public AiUserContext(Long userId, String role, String jwtToken) {
        this.userId = userId;
        this.role = role;
        this.jwtToken = jwtToken;
    }

    public static void set(AiUserContext context) {
        CURRENT.set(context);
    }

    public static AiUserContext get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    public Long getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public String getJwtToken() {
        return jwtToken;
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isSeller() {
        return "SELLER".equalsIgnoreCase(role);
    }

    public boolean isCustomer() {
        return "CUSTOMER".equalsIgnoreCase(role);
    }
}
