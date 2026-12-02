package com.smartorderlogistics.apigateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    @Bean
    public KeyResolver userOrIpKeyResolver() {

        return exchange -> exchange
                .getPrincipal()
                .map(principal ->
                        "USER:" + principal.getName()
                )
                .switchIfEmpty(
                        Mono.fromSupplier(() ->
                                "IP:" + extractClientIp(exchange)
                        )
                );
    }

    private String extractClientIp(
            ServerWebExchange exchange
    ) {

        String forwardedFor = exchange
                .getRequest()
                .getHeaders()
                .getFirst("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {

            return forwardedFor
                    .split(",")[0]
                    .trim();
        }

        if (exchange
                .getRequest()
                .getRemoteAddress() != null
                && exchange
                .getRequest()
                .getRemoteAddress()
                .getAddress() != null) {

            return exchange
                    .getRequest()
                    .getRemoteAddress()
                    .getAddress()
                    .getHostAddress();
        }

        return "UNKNOWN";
    }
}