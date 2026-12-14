package com.teletrac.deviceevent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record DeviceEventRequest(
        @JsonProperty("RecordType")
        @NotBlank(message = "RecordType is mandatory")
        @Size(max = 50, message = "RecordType must be at most 50 characters")
        String recordType,

        @JsonProperty("DeviceId")
        @NotBlank(message = "DeviceId is mandatory")
        @Size(max = 64, message = "DeviceId must be at most 64 characters")
        String deviceId,

        @JsonProperty("EventDateTime")
        @NotNull(message = "EventDateTime is mandatory")
        @PastOrPresent(message = "EventDateTime cannot be in the future")
        Instant eventDateTime,

        @JsonProperty("FieldA")
        @NotNull(message = "FieldA is mandatory")
        Integer fieldA,

        @JsonProperty("FieldB")
        @NotBlank(message = "FieldB is mandatory")
        @Size(max = 255, message = "FieldB must be at most 255 characters")
        String fieldB,

        @JsonProperty("FieldC")
        @NotNull(message = "FieldC is mandatory")
        @Digits(
                integer = 13,
                fraction = 6,
                message = "FieldC must have at most 13 integer digits and 6 decimal places"
        )
        BigDecimal fieldC
) {
}
