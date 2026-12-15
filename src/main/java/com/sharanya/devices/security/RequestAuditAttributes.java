package com.sharanya.devices.security;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestAuditAttributes {

    public static final String DEVICE_ID = RequestAuditAttributes.class.getName() + ".deviceId";
    public static final String ERROR_MESSAGE = RequestAuditAttributes.class.getName() + ".errorMessage";

    private RequestAuditAttributes() {
    }

    public static void setErrorMessage(HttpServletRequest request, String message) {
        request.setAttribute(ERROR_MESSAGE, message);
    }

    public static void setDeviceId(HttpServletRequest request, String deviceId) {
        request.setAttribute(DEVICE_ID, deviceId);
    }
}
