package com.smartorderlogistics.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;

import reactor.core.publisher.Mono;

import java.time.Instant;

@Component
public class RequestResponseLoggingGlobalFilter
        implements GlobalFilter, Ordered {

    private static final Logger log =
            LoggerFactory.getLogger(RequestResponseLoggingGlobalFilter.class);

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-Id";

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        ServerHttpRequest request = exchange.getRequest();

        String method = request.getMethod() != null
                ? request.getMethod().name()
                : "UNKNOWN";

        String path = request.getURI().getPath();

        String correlationId = request
                .getHeaders()
                .getFirst(CORRELATION_ID_HEADER);

        String userAgent = request
                .getHeaders()
                .getFirst(HttpHeaders.USER_AGENT);

        String clientIp = extractClientIp(request);

        Instant startTime = Instant.now();

        log.info(
                "Gateway request started | method={} path={} correlationId={} clientIp={} userAgent={}",
                method,
                path,
                correlationId,
                clientIp,
                userAgent
        );

        return chain
                .filter(exchange)
                .doFinally(signalType -> {

                    long durationMs =
                            java.time.Duration
                                    .between(startTime, Instant.now())
                                    .toMillis();

                    Integer statusCode = exchange
                            .getResponse()
                            .getStatusCode() != null
                            ? exchange
                            .getResponse()
                            .getStatusCode()
                            .value()
                            : null;

                    log.info(
                            "Gateway request completed | method={} path={} correlationId={} status={} durationMs={} signal={}",
                            method,
                            path,
                            correlationId,
                            statusCode,
                            durationMs,
                            signalType
                    );
                });
    }

    private String extractClientIp(
            ServerHttpRequest request
    ) {

        String forwardedFor = request
                .getHeaders()
                .getFirst("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        if (request.getRemoteAddress() != null
                && request.getRemoteAddress().getAddress() != null) {

            return request
                    .getRemoteAddress()
                    .getAddress()
                    .getHostAddress();
        }

        return "UNKNOWN";
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}