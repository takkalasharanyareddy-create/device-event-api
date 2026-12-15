package com.sharanya.devices.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestSizeLimitFilterTest {

    private final RequestSizeLimitFilter filter = new RequestSizeLimitFilter(new ObjectMapper());

    @Test
    void rejectsDeclaredOversizedJsonBeforeDownstreamProcessing() throws Exception {
        MockHttpServletRequest request = jsonRequest("x".repeat(4097));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            throw new AssertionError("Oversized requests must not reach downstream");
        });

        assertEquals(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, response.getStatus());
        assertTrue(response.getContentAsString().contains("Request body exceeds maximum allowed size"));
    }

    @Test
    void preservesAcceptableJsonBodyForDownstreamProcessing() throws Exception {
        String body = "{\"DeviceId\":\"357370040159770\"}";
        MockHttpServletRequest request = jsonRequest(body);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                assertEquals(
                        body,
                        new String(
                                servletRequest.getInputStream().readAllBytes(),
                                StandardCharsets.UTF_8
                        )
                )
        );

        assertEquals(HttpServletResponse.SC_OK, response.getStatus());
        assertEquals(
                "357370040159770",
                request.getAttribute(RequestAuditAttributes.DEVICE_ID)
        );
    }

    private MockHttpServletRequest jsonRequest(String body) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/device-events");
        request.setContentType("application/json");
        request.setCharacterEncoding("UTF-8");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }
}
