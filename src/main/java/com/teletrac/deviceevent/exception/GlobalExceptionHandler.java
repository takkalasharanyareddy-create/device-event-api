package com.teletrac.deviceevent.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.teletrac.deviceevent.dto.ApiErrorResponse;
import com.teletrac.deviceevent.dto.DuplicateDeviceEventErrorResponse;
import com.teletrac.deviceevent.dto.ValidationErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException exception
    ) {
        var errors = new LinkedHashMap<String, String>();
        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                ));

        ValidationErrorResponse response = new ValidationErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Validation failed",
                errors
        );
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(DuplicateDeviceEventException.class)
    public ResponseEntity<DuplicateDeviceEventErrorResponse> handleDuplicateEvent(
            DuplicateDeviceEventException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new DuplicateDeviceEventErrorResponse(
                        HttpStatus.CONFLICT.value(),
                        exception.getMessage(),
                        "Duplicate device event"
                ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ValidationErrorResponse> handleUnreadableRequest(
            HttpMessageNotReadableException exception
    ) {
        String field = findInvalidField(exception);
        String errorKey = field == null || field.isEmpty()
                ? "request"
                : Character.toLowerCase(field.charAt(0)) + field.substring(1);
        String errorMessage = "EventDateTime".equalsIgnoreCase(field)
                ? "EventDateTime must be a valid ISO-8601 date-time, for example 2014-05-12T05:09:48Z"
                : "Request body contains an invalid value";

        ValidationErrorResponse response = new ValidationErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid request body",
                Map.of(errorKey, errorMessage)
        );
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(ResponseStatusException exception) {
        var status = exception.getStatusCode();
        String message = exception.getReason() == null ? status.toString() : exception.getReason();
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(status.value(), message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        log.error("Unexpected application error", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        "An unexpected error occurred"
                ));
    }

    private String findInvalidField(HttpMessageNotReadableException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof JsonMappingException mappingException
                    && !mappingException.getPath().isEmpty()) {
                return mappingException.getPath().get(0).getFieldName();
            }
            cause = cause.getCause();
        }
        return null;
    }
}
