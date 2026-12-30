package com.mymart.ai.config;

import com.mymart.ai.context.AiUserContext;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;

/**
 * Propagates the end user's JWT to downstream public APIs called by AI tools
 * (orders, seller profile, admin dashboard). Downstream services validate the
 * token and enforce their own role/ownership rules — the AI service never
 * bypasses authorization.
 */
@Component
public class JwtForwardingFeignInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        AiUserContext ctx = AiUserContext.get();
        if (ctx != null && ctx.getJwtToken() != null && !ctx.getJwtToken().isBlank()) {
            template.header("Authorization", "Bearer " + ctx.getJwtToken());
        }
    }
}
