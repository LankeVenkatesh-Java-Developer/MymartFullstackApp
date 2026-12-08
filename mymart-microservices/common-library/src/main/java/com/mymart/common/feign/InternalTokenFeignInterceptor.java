package com.mymart.common.feign;

import com.mymart.common.security.InternalAuthFilter;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Automatically attaches the {@code X-Internal-Token} header to every outgoing
 * Feign request when {@code app.internal.token} is configured, so service-to-service
 * calls satisfy {@link InternalAuthFilter} on the callee side.
 */
@Slf4j
@Component
public class InternalTokenFeignInterceptor implements RequestInterceptor {

    private final String internalToken;

    public InternalTokenFeignInterceptor(@Value("${app.internal.token:}") String internalToken) {
        this.internalToken = internalToken;
    }

    @Override
    public void apply(RequestTemplate template) {
        if (internalToken != null && !internalToken.isBlank()) {
            template.header(InternalAuthFilter.TOKEN_HEADER, internalToken);
        }
    }
}
