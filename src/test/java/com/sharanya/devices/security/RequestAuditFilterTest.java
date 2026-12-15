package com.sharanya.devices.security;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestAuditFilterTest {

    private final RequestAuditFilter filter = new RequestAuditFilter();
    private final Logger logger = (Logger) LoggerFactory.getLogger("REQUEST_AUDIT");
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void setUp() {
        appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        appender.start();
        logger.addAppender(appender);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("device-client", null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        appender.stop();
        SecurityContextHolder.clearContext();
    }

    @Test
    void logsOnlyMetadataForSuccessfulRequestsAndPassesResponseThrough() throws Exception {
        String requestBody = "{\"DeviceId\":\"357370040159770\"}";
        String responseBody = "{\"Id\":1}";
        MockHttpServletRequest request = jsonRequest("POST", "/api/device-events", requestBody);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            servletRequest.getInputStream().readAllBytes();
            HttpServletResponse cachedResponse = (HttpServletResponse) servletResponse;
            cachedResponse.setContentType("application/json");
            cachedResponse.getWriter().write(responseBody);
        });

        ILoggingEvent completed = appender.list.get(1);
        assertTrue(completed.getFormattedMessage().contains("user=device-client"));
        assertTrue(completed.getFormattedMessage().contains("status=200"));
        assertTrue(completed.getFormattedMessage().contains("outcome=COMPLETED"));
        assertTrue(!completed.getFormattedMessage().contains("DeviceId"));
        assertTrue(!completed.getFormattedMessage().contains("responseBody"));
        assertEquals(response.getHeader("X-Request-ID"), completed.getMDCPropertyMap().get("requestId"));
        assertEquals(responseBody, response.getContentAsString());
    }

    @Test
    void logsDeviceIdAndSanitizedErrorMessageForHttpErrorsWithoutPayloads() throws Exception {
        String requestBody = "{\"DeviceId\":\"357370040159770\"}";
        String responseBody = "{\"message\":\"Device event already exists\"}";
        MockHttpServletRequest request = jsonRequest("POST", "/api/device-events", requestBody);
        RequestAuditAttributes.setDeviceId(request, "357370040159770");
        RequestAuditAttributes.setErrorMessage(request, "Duplicate event\nretry");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            HttpServletResponse cachedResponse = (HttpServletResponse) servletResponse;
            cachedResponse.setStatus(HttpServletResponse.SC_CONFLICT);
            cachedResponse.setContentType("application/json");
            cachedResponse.getWriter().write(responseBody);
        });

        ILoggingEvent completed = appender.list.get(1);
        assertTrue(completed.getFormattedMessage().contains("status=409"));
        assertTrue(completed.getFormattedMessage().contains("outcome=FAILED"));
        assertTrue(completed.getFormattedMessage().contains("deviceId=357370040159770"));
        assertTrue(completed.getFormattedMessage().contains("errorMessage=Duplicate event\\nretry"));
        assertTrue(!completed.getFormattedMessage().contains(responseBody));
        assertEquals(responseBody, response.getContentAsString());
    }

    @Test
    void failedRequestWithoutAuthenticatedDeviceIdDoesNotLogOne() throws Exception {
        MockHttpServletRequest request = jsonRequest(
                "POST",
                "/api/device-events",
                "{\"DeviceId\":\"should-not-be-read\"}"
        );
        SecurityContextHolder.clearContext();
        RequestAuditAttributes.setErrorMessage(request, "Missing or invalid token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                ((HttpServletResponse) servletResponse).setStatus(
                        HttpServletResponse.SC_UNAUTHORIZED
                )
        );

        ILoggingEvent completed = appender.list.get(1);
        assertTrue(completed.getFormattedMessage().contains("user=anonymous"));
        assertTrue(completed.getFormattedMessage().contains("errorMessage=Missing or invalid token"));
        assertTrue(completed.getFormattedMessage().contains("deviceId="));
        assertTrue(!completed.getFormattedMessage().contains("should-not-be-read"));
    }

    @Test
    void truncatesLongFailureMessagesInAuditLog() throws Exception {
        MockHttpServletRequest request = jsonRequest("POST", "/api/device-events", "{}");
        RequestAuditAttributes.setErrorMessage(request, "x".repeat(600));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                ((HttpServletResponse) servletResponse).setStatus(
                        HttpServletResponse.SC_BAD_REQUEST
                )
        );

        String completed = appender.list.get(1).getFormattedMessage();
        assertTrue(completed.contains("x".repeat(512)));
        assertTrue(!completed.contains("x".repeat(513)));
    }

    @Test
    void preservesFormParametersForDownstreamHandlers() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/h2-console/login.do");
        request.setContentType("application/x-www-form-urlencoded");
        request.setParameter("user", "sa");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                assertEquals("sa", servletRequest.getParameter("user")));

        assertTrue(appender.list.get(1).getFormattedMessage().contains("status=200"));
    }

    @Test
    void logsDatabaseFailureAsServerErrorAndRethrowsIt() throws Exception {
        String requestBody = "{\"DeviceId\":\"357370040159770\"}";
        MockHttpServletRequest request = jsonRequest("POST", "/api/device-events", requestBody);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(IllegalStateException.class, () -> filter.doFilter(
                request,
                response,
                (servletRequest, servletResponse) -> {
                    servletRequest.getInputStream().readAllBytes();
                    throw new IllegalStateException("database unavailable");
                }
        ));

        ILoggingEvent completed = appender.list.get(1);
        assertTrue(completed.getFormattedMessage().contains("status=500"));
        assertTrue(completed.getFormattedMessage().contains("outcome=FAILED"));
        assertTrue(completed.getFormattedMessage().contains("exception=IllegalStateException"));
    }

    private MockHttpServletRequest jsonRequest(String method, String path, String body) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setContentType("application/json");
        request.setCharacterEncoding("UTF-8");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }
}
