package com.smartorderlogistics.logisticsservice.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@TestConfiguration
@EnableWebSecurity
@EnableMethodSecurity
public class ShipmentControllerTestSecurityConfig {

    @Bean
    SecurityFilterChain testSecurityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                /*
                 * Unauthenticated requests must return 401.
                 */
                .exceptionHandling(exceptionHandling ->
                        exceptionHandling.authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        /*
                         * Public actuator endpoints.
                         */
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info"
                        )
                        .permitAll()

                        /*
                         * CREATE SHIPMENT
                         *
                         * USER              -> 403
                         * LOGISTICS_OPERATOR -> allowed
                         * ADMIN             -> allowed
                         */
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/shipments"
                        )
                        .hasAnyRole(
                                "LOGISTICS_OPERATOR",
                                "ADMIN"
                        )

                        /*
                         * READ SHIPMENT
                         *
                         * USER              -> allowed
                         * LOGISTICS_OPERATOR -> allowed
                         * ADMIN             -> allowed
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/shipments/**"
                        )
                        .hasAnyRole(
                                "USER",
                                "LOGISTICS_OPERATOR",
                                "ADMIN"
                        )

                        /*
                         * UPDATE SHIPMENT STATUS
                         *
                         * USER              -> 403
                         * LOGISTICS_OPERATOR -> allowed
                         * ADMIN             -> allowed
                         */
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/shipments/*/status"
                        )
                        .hasAnyRole(
                                "LOGISTICS_OPERATOR",
                                "ADMIN"
                        )

                        /*
                         * Everything else requires authentication.
                         */
                        .anyRequest()
                        .authenticated()
                );

        return http.build();
    }
}