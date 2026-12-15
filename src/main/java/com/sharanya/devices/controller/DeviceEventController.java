package com.sharanya.devices.controller;

import com.sharanya.devices.dto.ApiErrorResponse;
import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.dto.DeviceEventResponse;
import com.sharanya.devices.dto.DuplicateDeviceEventErrorResponse;
import com.sharanya.devices.dto.ValidationErrorResponse;
import com.sharanya.devices.service.DeviceEventService;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/device-events")
public class DeviceEventController {

    private final DeviceEventService service;

    public DeviceEventController(DeviceEventService service) {
        this.service = service;
    }

    @PostMapping("/echo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Event saved; request payload returned",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DeviceEventRequest.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate event business key",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DuplicateDeviceEventErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<DeviceEventRequest> echo(
            @Valid @RequestBody DeviceEventRequest payload
    ) {
        service.create(payload);
        return ResponseEntity.ok(payload);
    }

    @PostMapping("/device")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Event saved; DeviceId returned",
                    useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Request validation failed",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate event business key",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DuplicateDeviceEventErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Map<String, String>> device(
            @Valid @RequestBody DeviceEventRequest payload
    ) {
        service.create(payload);
        return ResponseEntity.ok(Map.of("DeviceId", payload.deviceId()));
    }

    @PostMapping("/nocontent")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Event saved; no response body"),
            @ApiResponse(responseCode = "400", description = "Request validation failed",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate event business key",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DuplicateDeviceEventErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> noContent(
            @Valid @RequestBody DeviceEventRequest payload
    ) {
        service.create(payload);
        return ResponseEntity.noContent().build();
    }

    @Hidden
    @PostMapping("/**")
    public ResponseEntity<Void> unsupportedPost() {
        return ResponseEntity.badRequest().build();
    }

    @GetMapping
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Events returned",
                    useReturnTypeSchema = true),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public Page<DeviceEventResponse> findAll(
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        int size = Math.min(pageable.getPageSize(), 100);
        Pageable boundedPageable = PageRequest.of(
                pageable.getPageNumber(),
                size,
                pageable.getSort()
        );
        return service.findAll(boundedPageable).map(DeviceEventResponse::from);
    }

    @PutMapping
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Event updated",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DeviceEventResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request validation failed",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No event matches the supplied business key",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<DeviceEventResponse> update(
            @Valid @RequestBody DeviceEventRequest payload
    ) {
        return ResponseEntity.ok(DeviceEventResponse.from(service.update(payload)));
    }

}
