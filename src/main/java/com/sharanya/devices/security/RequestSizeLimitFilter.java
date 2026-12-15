package com.sharanya.devices.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RequestSizeLimitFilter extends OncePerRequestFilter {

    private static final int MAX_BODY_BYTES = 4096;
    private final ObjectMapper objectMapper;

    public RequestSizeLimitFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (request.getContentLengthLong() > MAX_BODY_BYTES) {
                rejectRequestTooLarge(request, response);
            return;
        }

        String method = request.getMethod();
        if (!"POST".equals(method)
                && !"PUT".equals(method)
                && !"PATCH".equals(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (isFormRequest(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            rejectRequestTooLarge(request, response);
            return;
        }

        setDeviceIdForAudit(request, body);
        filterChain.doFilter(new CachedBodyHttpServletRequest(request, body), response);
    }

    private void setDeviceIdForAudit(HttpServletRequest request, byte[] body) {
        if (!isJsonRequest(request) || body.length == 0) {
            return;
        }
        try {
            JsonNode payload = objectMapper.readTree(body);
            JsonNode deviceId = payload.path("DeviceId");
            if (deviceId.isMissingNode()) {
                deviceId = payload.path("deviceId");
            }
            if (deviceId.isTextual()) {
                RequestAuditAttributes.setDeviceId(request, deviceId.textValue());
            }
        } catch (IOException ignored) {
            // Invalid JSON has no reliably extractable device ID; normal request handling reports the error.
        }
    }

    private boolean isJsonRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null
                && contentType.split(";", 2)[0].trim().equalsIgnoreCase("application/json");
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

    private void rejectRequestTooLarge(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String message = "Request body exceeds maximum allowed size";
        RequestAuditAttributes.setErrorMessage(request, message);
        response.getWriter().write("""
                {"status":413,"message":"Request body exceeds maximum allowed size"}
                """);
    }
}
