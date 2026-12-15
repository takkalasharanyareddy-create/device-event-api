package com.sharanya.devices.security;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenAuthenticationPropertiesTest {

    @Test
    void rejectsBlankTokens() {
        TokenAuthenticationProperties properties = new TokenAuthenticationProperties();
        properties.setTokens(Map.of("device-client", ""));

        assertThrows(IllegalStateException.class, properties::validateTokens);
    }

    @Test
    void rejectsShortTokens() {
        TokenAuthenticationProperties properties = new TokenAuthenticationProperties();
        properties.setTokens(Map.of("device-client", "short"));

        assertThrows(IllegalStateException.class, properties::validateTokens);
    }
}
