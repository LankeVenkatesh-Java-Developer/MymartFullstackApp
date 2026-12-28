package com.mymart.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Ensures every request entering through the gateway carries an
 * {@code X-Correlation-Id}. An inbound ID is preserved (useful when the
 * frontend or an upstream caller supplies one); otherwise a UUID is generated.
 * The ID is forwarded to downstream services, which pick it up via
 * {@code com.mymart.common.tracing.CorrelationIdFilter}.
 */
@Component
public class CorrelationIdGatewayFilter implements GlobalFilter, Ordered {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String correlationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        ServerHttpRequest mutated = request.mutate()
                .header(CORRELATION_ID_HEADER, correlationId)
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    @Override
    public int getOrder() {
        // Run before JWT validation so the ID is present even on rejected requests
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
