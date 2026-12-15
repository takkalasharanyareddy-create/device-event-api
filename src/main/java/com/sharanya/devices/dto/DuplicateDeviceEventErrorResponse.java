package com.sharanya.devices.dto;

public record DuplicateDeviceEventErrorResponse(
        int status,
        String message,
        String error
) {
}
