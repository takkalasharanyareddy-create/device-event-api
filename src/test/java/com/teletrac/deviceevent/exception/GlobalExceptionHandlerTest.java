package com.teletrac.deviceevent.exception;

import com.teletrac.deviceevent.dto.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    @Test
    void unexpectedExceptionsReturnGenericInternalServerError() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpected(new IllegalStateException("database is unavailable"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(
                new ApiErrorResponse(500, "An unexpected error occurred"),
                response.getBody()
        );
    }
}
