package com.sharanya.devices.security;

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
import java.util.LinkedHashMap;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class TokenAuthenticationFilter extends OncePerRequestFilter {

    private final Map<String, String> usersByTokenHash;

    public TokenAuthenticationFilter(Map<String, String> tokensByUser) {
        Map<String, String> validated = Map.copyOf(tokensByUser);
        Map<String, String> usersByHash = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : validated.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isBlank()) {
                throw new IllegalArgumentException(
                        "API token '" + entry.getKey() + "' must not be blank"
                );
            }
            String tokenHash = hashToken(entry.getValue());
            String existingUser = usersByHash.putIfAbsent(tokenHash, entry.getKey());
            if (existingUser != null) {
                throw new IllegalArgumentException(
                        "API token must be unique across users"
                );
            }
        }
        this.usersByTokenHash = Map.copyOf(usersByHash);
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
        if (receivedToken.isBlank()) {
            return null;
        }
        return usersByTokenHash.get(hashToken(receivedToken));
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}