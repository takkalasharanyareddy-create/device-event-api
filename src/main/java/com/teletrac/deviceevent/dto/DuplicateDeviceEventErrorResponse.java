package com.teletrac.deviceevent.dto;

public record DuplicateDeviceEventErrorResponse(
        int status,
        String message,
        String error
) {
}
