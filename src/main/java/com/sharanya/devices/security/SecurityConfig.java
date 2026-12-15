package com.sharanya.devices.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sharanya.devices.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(TokenAuthenticationProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            TokenAuthenticationProperties tokenProperties,
            Environment environment,
            ObjectMapper objectMapper
    ) throws Exception {

        boolean h2ConsoleEnabled = java.util.Arrays.asList(environment.getActiveProfiles())
                .contains("dev");

        http
                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .headers(headers -> headers
                        .frameOptions(frameOptions -> frameOptions.sameOrigin())
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                                "/actuator/health",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                    ).permitAll();
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    auth.anyRequest().hasRole("API_USER");
                })

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, ex) -> {

                                    RequestAuditAttributes.setErrorMessage(
                                            request,
                                            "Missing or invalid token"
                                    );
                                    response.setStatus(
                                            HttpServletResponse.SC_UNAUTHORIZED
                                    );

                                    response.setContentType("application/json");

                                    response.setHeader(
                                            "WWW-Authenticate", "Bearer"
                                    );

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            new ApiErrorResponse(
                                                    HttpServletResponse.SC_UNAUTHORIZED,
                                                    "Missing or invalid token"
                                            )
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, ex) -> {

                                    RequestAuditAttributes.setErrorMessage(
                                            request,
                                            "Access denied"
                                    );
                                    response.setStatus(
                                            HttpServletResponse.SC_FORBIDDEN
                                    );

                                    response.setContentType("application/json");

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            new ApiErrorResponse(
                                                    HttpServletResponse.SC_FORBIDDEN,
                                                    "Access denied"
                                            )
                                    );
                                }
                        )
                )

                .addFilterBefore(
                        new TokenAuthenticationFilter(tokenProperties.getTokens()),
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        new RequestAuditFilter(),
                        TokenAuthenticationFilter.class
                )
                .addFilterAfter(
                        new RequestSizeLimitFilter(objectMapper),
                        AuthorizationFilter.class
                );

        return http.build();
    }
}
