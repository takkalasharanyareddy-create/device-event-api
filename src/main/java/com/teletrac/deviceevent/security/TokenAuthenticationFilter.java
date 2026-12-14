package com.teletrac.deviceevent.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class TokenAuthenticationFilter extends OncePerRequestFilter {

    private final Map<String, String> tokensByUser;

    public TokenAuthenticationFilter(Map<String, String> tokensByUser) {
        this.tokensByUser = Map.copyOf(tokensByUser);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")) {

            String receivedToken =
                    authorizationHeader.substring(7);

            String username = findUsername(receivedToken);
            if (username != null) {

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                username,
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_API_USER"))
                        );

                SecurityContext context =
                        SecurityContextHolder.createEmptyContext();

                context.setAuthentication(authentication);

                SecurityContextHolder.setContext(context);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String findUsername(String receivedToken) {
        byte[] receivedBytes = receivedToken.getBytes(StandardCharsets.UTF_8);
        for (Map.Entry<String, String> tokenEntry : tokensByUser.entrySet()) {
            if (MessageDigest.isEqual(
                    tokenEntry.getValue().getBytes(StandardCharsets.UTF_8),
                    receivedBytes
            )) {
                return tokenEntry.getKey();
            }
        }
        return null;
    }
}