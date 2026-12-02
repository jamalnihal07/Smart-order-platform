package com.smartorderlogistics.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class RequestCorrelationFilter
        extends OncePerRequestFilter {

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-Id";

    private static final String MDC_CORRELATION_ID =
            "correlationId";

    private static final int MAX_CORRELATION_ID_LENGTH = 100;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String correlationId =
                resolveCorrelationId(request);

        try {
            MDC.put(
                    MDC_CORRELATION_ID,
                    correlationId
            );

            response.setHeader(
                    CORRELATION_ID_HEADER,
                    correlationId
            );

            filterChain.doFilter(
                    request,
                    response
            );

        } finally {
            MDC.remove(MDC_CORRELATION_ID);
        }
    }

    private String resolveCorrelationId(
            HttpServletRequest request
    ) {

        String incomingCorrelationId =
                request.getHeader(
                        CORRELATION_ID_HEADER
                );

        if (StringUtils.hasText(incomingCorrelationId)
                && incomingCorrelationId.length()
                <= MAX_CORRELATION_ID_LENGTH) {

            return incomingCorrelationId.trim();
        }

        return UUID.randomUUID().toString();
    }
}