package com.teletrac.deviceevent.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
        String username = currentUsername();
        long startTime = System.nanoTime();
        byte[] requestBody = new byte[0];
        ContentCachingRequestWrapper lazyRequest = null;
        ContentCachingResponseWrapper cachedResponse = new ContentCachingResponseWrapper(response);

        MDC.put(REQUEST_ID_MDC_KEY, requestId);
        cachedResponse.setHeader(REQUEST_ID_HEADER, requestId);

        AUDIT_LOG.info(
                "REQUEST_RECEIVED user={} method={} path={}",
                username,
                request.getMethod(),
                request.getRequestURI()
        );

        try {
            HttpServletRequest cachedRequest;
            if (isFormRequest(request)) {
                lazyRequest = new ContentCachingRequestWrapper(request, Integer.MAX_VALUE);
                cachedRequest = lazyRequest;
            } else {
                requestBody = request.getInputStream().readAllBytes();
                cachedRequest = new CachedBodyHttpServletRequest(request, requestBody);
            }
            filterChain.doFilter(cachedRequest, cachedResponse);
            if (lazyRequest != null) {
                requestBody = lazyRequest.getContentAsByteArray();
            }
            logCompletion(
                    request,
                    requestBody,
                    cachedResponse,
                    username,
                    startTime
            );
        } catch (IOException | ServletException | RuntimeException exception) {
            int status = cachedResponse.getStatus() >= HttpServletResponse.SC_BAD_REQUEST
                    ? cachedResponse.getStatus()
                    : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            String failureReason = exception.getMessage() == null
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage();
            AUDIT_LOG.error(
                    "REQUEST_COMPLETED user={} method={} path={} status={} durationMs={} outcome=ERROR failureReason={} exception={} requestBody={} responseBody={}",
                    username,
                    request.getMethod(),
                    request.getRequestURI(),
                    status,
                    elapsedMilliseconds(startTime),
                    body(failureReason.getBytes(StandardCharsets.UTF_8)),
                    exception.getClass().getSimpleName(),
                    body(lazyRequest == null
                            ? requestBody
                            : lazyRequest.getContentAsByteArray()),
                    responseBody(cachedResponse)
            );
            throw exception;
        } finally {
            try {
                cachedResponse.copyBodyToResponse();
            } finally {
                MDC.remove(REQUEST_ID_MDC_KEY);
            }
        }
    }

    private void logCompletion(
            HttpServletRequest request,
            byte[] requestBody,
            ContentCachingResponseWrapper response,
            String username,
            long startTime
    ) {
        int status = response.getStatus();
        String responseBody = responseBody(response);
        boolean failed = status >= HttpServletResponse.SC_BAD_REQUEST;
        String failureReason = !failed
                ? ""
                : responseBody.isBlank() ? "HTTP status " + status : responseBody;
        AUDIT_LOG.info(
                "REQUEST_COMPLETED user={} method={} path={} status={} durationMs={} outcome={} failureReason={} requestBody={} responseBody={}",
                username,
                request.getMethod(),
                request.getRequestURI(),
                status,
                elapsedMilliseconds(startTime),
                failed ? "FAILED" : "COMPLETED",
                failureReason,
                body(requestBody),
                responseBody
        );
    }

    private String body(byte[] content) {
        return new String(content, StandardCharsets.UTF_8)
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private String responseBody(ContentCachingResponseWrapper response) {
        return body(response.getContentAsByteArray());
    }

    private boolean isFormRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return false;
        }
        String mediaType = contentType.split(";", 2)[0].trim();
        return "application/x-www-form-urlencoded".equalsIgnoreCase(mediaType)
                || "multipart/form-data".equalsIgnoreCase(mediaType);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "anonymous";
        }
        return authentication.getName();
    }

    private long elapsedMilliseconds(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }
}
