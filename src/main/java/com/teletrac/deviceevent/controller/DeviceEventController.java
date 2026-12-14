package com.teletrac.deviceevent.controller;

import com.teletrac.deviceevent.dto.ApiErrorResponse;
import com.teletrac.deviceevent.dto.AuthenticationErrorResponse;
import com.teletrac.deviceevent.dto.DeviceEventRequest;
import com.teletrac.deviceevent.dto.DeviceEventResponse;
import com.teletrac.deviceevent.dto.DuplicateDeviceEventErrorResponse;
import com.teletrac.deviceevent.dto.ValidationErrorResponse;
import com.teletrac.deviceevent.service.DeviceEventService;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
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
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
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
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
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

    @GetMapping()
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Events returned",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = DeviceEventResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected application error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public List<DeviceEventResponse> findAll() {
        return service.findAll().stream()
                .map(DeviceEventResponse::from)
                .toList();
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
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthenticationErrorResponse.class))),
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
