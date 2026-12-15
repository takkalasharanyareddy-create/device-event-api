package com.sharanya.devices.exception;

import com.sharanya.devices.dto.ApiErrorResponse;
import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.dto.ValidationErrorResponse;
import com.sharanya.devices.security.RequestAuditAttributes;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    void endpoint(DeviceEventRequest request) {
    }

    @Test
    void unexpectedExceptionsReturnGenericInternalServerError() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpected(
                        new IllegalStateException("database is unavailable"),
                        request
                );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(
                new ApiErrorResponse(500, "An unexpected error occurred"),
                response.getBody()
        );
        assertEquals(
                "An unexpected error occurred",
                request.getAttribute(
                        RequestAuditAttributes.ERROR_MESSAGE
                )
        );
    }

    @Test
    void validationErrorsAreIncludedInAuditMessageWithoutValues() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        DeviceEventRequest invalidRequest = new DeviceEventRequest(
                null, null, null, null, null, null
        );
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(invalidRequest, "request");
        bindingResult.addError(new FieldError(
                "request",
                "recordType",
                null,
                false,
                null,
                null,
                "RecordType is mandatory"
        ));
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod(
                        "endpoint",
                        DeviceEventRequest.class
                ),
                0
        );
        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(parameter, bindingResult);
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<ValidationErrorResponse> response =
                handler.handleValidationErrors(exception, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(
                "Validation failed: recordType: RecordType is mandatory",
                request.getAttribute(RequestAuditAttributes.ERROR_MESSAGE)
        );
        assertEquals(
                Map.of("recordType", "RecordType is mandatory"),
                response.getBody().errors()
        );
    }
}
