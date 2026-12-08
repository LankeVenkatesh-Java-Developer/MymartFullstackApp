package com.mymart.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Guards service-to-service {@code /internal/**} endpoints.
 *
 * When {@code app.internal.token} is configured (production), every request to
 * {@code /internal/**} must carry a matching {@code X-Internal-Token} header.
 * Feign clients automatically attach it via {@link com.mymart.common.feign.InternalTokenFeignInterceptor}.
 *
 * When the token is blank (local development), internal endpoints remain open —
 * they are still unreachable through the API gateway (no /internal/** route).
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InternalAuthFilter extends OncePerRequestFilter {

    public static final String TOKEN_HEADER = "X-Internal-Token";

    private final String internalToken;

    public InternalAuthFilter(@Value("${app.internal.token:}") String internalToken) {
        this.internalToken = internalToken;
        if (internalToken == null || internalToken.isBlank()) {
            log.warn("app.internal.token is not set - /internal/** endpoints are UNAUTHENTICATED (dev mode only)");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/internal")) {
            filterChain.doFilter(request, response);
            return;
        }

        if (internalToken == null || internalToken.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        String provided = request.getHeader(TOKEN_HEADER);
        if (provided != null && constantTimeEquals(provided, internalToken)) {
            filterChain.doFilter(request, response);
            return;
        }

        log.warn("Rejected unauthenticated internal request: {} {}", request.getMethod(), path);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"message\":\"Internal service authentication required\"}");
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }
}
