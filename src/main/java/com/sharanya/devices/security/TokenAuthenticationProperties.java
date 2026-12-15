package com.sharanya.devices.security;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "app.security")
public class TokenAuthenticationProperties {

    private static final int MINIMUM_TOKEN_LENGTH = 16;
    private Map<String, String> tokens = new LinkedHashMap<>();

    public Map<String, String> getTokens() {
        return tokens;
    }

    public void setTokens(Map<String, String> tokens) {
        this.tokens = tokens;
    }

    @PostConstruct
    void validateTokens() {
        if (tokens == null || tokens.isEmpty()) {
            throw new IllegalStateException("At least one API token must be configured");
        }
        for (Map.Entry<String, String> entry : tokens.entrySet()) {
            String token = entry.getValue();
            if (token == null || token.isBlank()) {
                throw new IllegalStateException(
                        "API token '" + entry.getKey() + "' must not be blank"
                );
            }
            if (token.length() < MINIMUM_TOKEN_LENGTH) {
                throw new IllegalStateException(
                        "API token '" + entry.getKey() + "' must be at least "
                                + MINIMUM_TOKEN_LENGTH + " characters"
                );
            }
        }
    }
}
