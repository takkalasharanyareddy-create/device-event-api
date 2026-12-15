package com.sharanya.devices.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenAuthenticationFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesTokenByHashLookup() throws Exception {
        TokenAuthenticationFilter filter = new TokenAuthenticationFilter(Map.of(
                "device-client", "device-token-123456",
                "fleet-service", "fleet-token-123456"
        ));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer fleet-token-123456");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> { });

        assertEquals(
                "fleet-service",
                SecurityContextHolder.getContext().getAuthentication().getName()
        );
    }

    @Test
    void rejectsBlankAuthorizationToken() throws Exception {
        TokenAuthenticationFilter filter = new TokenAuthenticationFilter(Map.of(
                "device-client", "device-token-123456"
        ));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> { });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rejectsDuplicateTokenValues() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new TokenAuthenticationFilter(Map.of(
                        "device-client", "shared-token-123456",
                        "fleet-service", "shared-token-123456"
                ))
        );
    }
}
