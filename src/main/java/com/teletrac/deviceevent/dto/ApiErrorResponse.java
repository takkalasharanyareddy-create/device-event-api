package com.teletrac.deviceevent.dto;

public record ApiErrorResponse(
        int status,
        String message
) {
}
