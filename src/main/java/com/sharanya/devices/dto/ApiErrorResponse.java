package com.sharanya.devices.dto;

public record ApiErrorResponse(
        int status,
        String message
) {
}
