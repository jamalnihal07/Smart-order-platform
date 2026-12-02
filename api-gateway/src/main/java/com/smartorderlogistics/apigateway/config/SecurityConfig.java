package com.smartorderlogistics.apigateway.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {

        SecretKeySpec secretKey = new SecretKeySpec(
                jwtSecret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        return NimbusReactiveJwtDecoder
                .withSecretKey(secretKey)
                .build();
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http
    ) {

        http
                /*
                 * This API is stateless and uses JWT bearer
                 * authentication instead of session cookies.
                 */
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                /*
                 * Authorization rules.
                 */
                .authorizeExchange(exchange -> exchange

                        /*
                         * Authentication endpoints must be publicly
                         * accessible because clients need to obtain JWTs.
                         */
                        .pathMatchers(
                                "/api/v1/auth/**"
                        ).permitAll()

                        /*
                         * Health and information endpoints required
                         * for operational monitoring.
                         */
                        .pathMatchers(
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll()

                        /*
                         * Everything else requires authentication.
                         */
                        .anyExchange()
                        .authenticated()
                )

                /*
                 * Configure the Gateway as an OAuth2 Resource Server.
                 *
                 * The ReactiveJwtDecoder validates the Bearer token.
                 */
                .oauth2ResourceServer(
                        oauth2 -> oauth2.jwt(jwt -> {})
                )

                /*
                 * HTTP security headers.
                 */
                .headers(headers -> headers

                        /*
                         * Adds:
                         *
                         * X-Content-Type-Options: nosniff
                         */
                        .contentTypeOptions(
                                contentTypeOptions -> {}
                        )

                        /*
                         * X-Frame-Options defaults to DENY.
                         */
                        .frameOptions(
                                frameOptions -> {}
                        )

                        /*
                         * Controls cross-origin referrer information.
                         */
                        .referrerPolicy(
                                referrerPolicy ->
                                        referrerPolicy.policy(
                                                ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy
                                                        .STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                                        )
                        )

                        /*
                         * Spring Security enables secure cache-control
                         * headers by default.
                         */
                        .cache(
                                cache -> {}
                        )
                );

        return http.build();
    }
}