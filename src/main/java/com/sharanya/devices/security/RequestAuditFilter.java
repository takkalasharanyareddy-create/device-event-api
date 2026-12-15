package com.sharanya.devices.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

public class RequestAuditFilter extends OncePerRequestFilter {

    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("REQUEST_AUDIT");
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String REQUEST_ID_MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        long startTime = System.nanoTime();
        boolean exceptionOccurred = false;
        String exceptionType = "";

        MDC.put(REQUEST_ID_MDC_KEY, requestId);
        try {
            response.setHeader(REQUEST_ID_HEADER, requestId);
            AUDIT_LOG.info(
                    "REQUEST_RECEIVED method={} path={} contentLength={}",
                    request.getMethod(),
                    sanitize(request.getRequestURI(), 512),
                    request.getContentLengthLong()
            );

            filterChain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            exceptionOccurred = true;
            exceptionType = exception.getClass().getSimpleName();
            throw exception;
        } finally {
            try {
                int status = response.getStatus();
                if (exceptionOccurred && !response.isCommitted() && status < 400) {
                    status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
                }
                boolean failed = exceptionOccurred || status >= HttpServletResponse.SC_BAD_REQUEST;
                if (failed) {
                    Object errorMessage = request.getAttribute(RequestAuditAttributes.ERROR_MESSAGE);
                    String auditMessage = errorMessage instanceof String message
                            ? message
                            : exceptionOccurred ? "Request processing failed" : "HTTP " + status;
                    Object deviceId = request.getAttribute(RequestAuditAttributes.DEVICE_ID);
                    AUDIT_LOG.info(
                            "REQUEST_COMPLETED user={} method={} path={} status={} durationMs={} outcome=FAILED exception={} deviceId={} errorMessage={}",
                            sanitize(currentUsername(), 128),
                            request.getMethod(),
                            sanitize(request.getRequestURI(), 512),
                            status,
                            elapsedMilliseconds(startTime),
                            exceptionType,
                            deviceId instanceof String id ? sanitize(id, 128) : "",
                            sanitize(auditMessage, 512)
                    );
                } else {
                    AUDIT_LOG.info(
                            "REQUEST_COMPLETED user={} method={} path={} status={} durationMs={} outcome=COMPLETED",
                            sanitize(currentUsername(), 128),
                            request.getMethod(),
                            sanitize(request.getRequestURI(), 512),
                            status,
                            elapsedMilliseconds(startTime)
                    );
                }
            } finally {
                MDC.remove(REQUEST_ID_MDC_KEY);
            }
        }
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return "anonymous";
        }
        return authentication.getName();
    }

    private long elapsedMilliseconds(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }

    private String sanitize(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String sanitized = value
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
        return sanitized.length() <= maxLength
                ? sanitized
                : sanitized.substring(0, maxLength);
    }
}
