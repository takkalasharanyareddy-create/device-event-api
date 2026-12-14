package com.teletrac.deviceevent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.teletrac.deviceevent.entity.DeviceEvent;

import java.math.BigDecimal;
import java.time.Instant;

public record DeviceEventResponse(
        @JsonProperty("Id") Long id,
        @JsonProperty("RecordType") String recordType,
        @JsonProperty("DeviceId") String deviceId,
        @JsonProperty("EventDateTime") Instant eventDateTime,
        @JsonProperty("FieldA") Integer fieldA,
        @JsonProperty("FieldB") String fieldB,
        @JsonProperty("FieldC") BigDecimal fieldC,
        @JsonProperty("CreatedBy") String createdBy,
        @JsonProperty("CreatedDate") Instant createdDate,
        @JsonProperty("ModifiedBy") String modifiedBy,
        @JsonProperty("ModifiedDate") Instant modifiedDate
) {
    public static DeviceEventResponse from(DeviceEvent event) {
        return new DeviceEventResponse(
                event.getId(),
                event.getRecordType(),
                event.getDeviceId(),
                event.getEventDateTime(),
                event.getFieldA(),
                event.getFieldB(),
                event.getFieldC(),
                event.getCreatedBy(),
                event.getCreatedDate(),
                event.getModifiedBy(),
                event.getModifiedDate()
        );
    }
}
