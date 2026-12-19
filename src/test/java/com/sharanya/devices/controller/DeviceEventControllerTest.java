package com.sharanya.devices.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.entity.DeviceEvent;
import com.sharanya.devices.exception.DuplicateDeviceEventException;
import com.sharanya.devices.service.DeviceEventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.sharanya.devices.repository.DeviceEventOutboxRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeviceEventControllerTest {

    private static final String TOKEN = "Bearer test-token-12345678";
    private static final String PAYLOAD = """
            {
              "RecordType": "xxx",
              "DeviceId": "357370040159770",
              "EventDateTime": "2014-05-12T05:09:48Z",
              "FieldA": 68,
              "FieldB": "xxx",
              "FieldC": 123.45
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DeviceEventService service;

    @MockitoBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @MockitoBean
    private DeviceEventOutboxRepository outboxRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void swaggerUiAndOpenApiDocsArePublicAndDocumentBearerAuthentication() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title", is("Device Event Service API")))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type", is("http")))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].get").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['200'].content['application/json'].schema.$ref",
                        is("#/components/schemas/DeviceEventResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['400'].content['application/json'].schema.$ref",
                        is("#/components/schemas/ValidationErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['401'].content['application/json'].schema.$ref",
                        is("#/components/schemas/ApiErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['403'].content['application/json'].schema.$ref",
                        is("#/components/schemas/ApiErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['404'].content['application/json'].schema.$ref",
                        is("#/components/schemas/ApiErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].put.responses['500'].content['application/json'].schema.$ref",
                        is("#/components/schemas/ApiErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].get.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].get.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['409'].content['application/json'].schema.$ref",
                        is("#/components/schemas/DuplicateDeviceEventErrorResponse")))
                .andExpect(jsonPath("$.paths['/api/device-events/echo'].post.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/device'].post.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events/nocontent'].post.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/device-events'].post").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/device-events/{id}']").doesNotExist());
    }

    @Test
    void specialPostRoutesReturnExpectedPayloadAndCreateEvents() throws Exception {
        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.DeviceId", is("357370040159770")))
                .andExpect(jsonPath("$.FieldC", is(123.45)));

        mockMvc.perform(post("/api/device-events/device")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD.replace("\"RecordType\": \"xxx\"", "\"RecordType\": \"device\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.DeviceId", is("357370040159770")))
                .andExpect(jsonPath("$.RecordType").doesNotExist());

        mockMvc.perform(post("/api/device-events/nocontent")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD.replace("\"RecordType\": \"xxx\"", "\"RecordType\": \"nocontent\"")))
                .andExpect(status().isNoContent());

        verify(service, times(3)).create(any(DeviceEventRequest.class));
        when(service.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(deviceEvent())));
        mockMvc.perform(get("/api/device-events")
                        .header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()", is(1)))
                .andExpect(jsonPath("$.content[0].CreatedBy", is("device-client")))
                .andExpect(jsonPath("$.content[0].CreatedDate").exists());
    }

    @Test
    void returnsConflictWhenServiceRejectsDuplicateEvent() throws Exception {
        when(service.create(any(DeviceEventRequest.class)))
                .thenThrow(new DuplicateDeviceEventException(
                        "Device event already exists for DeviceId: 357370040159770"
                ));

        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.message", is(
                        "Device event already exists for DeviceId: 357370040159770"
                )))
                .andExpect(jsonPath("$.error", is("Duplicate device event")));

    }

    @Test
    void updatesMutableFieldsByCompositeKeyAndReturnsUpdatedEvent() throws Exception {
        DeviceEvent updated = deviceEvent();
        updated.setFieldA(69);
        updated.setFieldB("updated");
        updated.setFieldC(new BigDecimal("456.78"));
        updated.setModifiedBy("device-client");
        updated.setModifiedDate(Instant.parse("2024-01-01T00:00:00Z"));
        when(service.update(any(DeviceEventRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/device-events")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "RecordType": "xxx",
                                  "DeviceId": "357370040159770",
                                  "EventDateTime": "2014-05-12T05:09:48Z",
                                  "FieldA": 69,
                                  "FieldB": "updated",
                                  "FieldC": 456.78
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RecordType", is("xxx")))
                .andExpect(jsonPath("$.DeviceId", is("357370040159770")))
                .andExpect(jsonPath("$.FieldA", is(69)))
                .andExpect(jsonPath("$.FieldB", is("updated")))
                .andExpect(jsonPath("$.FieldC", is(456.78)))
                .andExpect(jsonPath("$.ModifiedBy", is("device-client")))
                .andExpect(jsonPath("$.ModifiedDate").exists());

        verify(service).update(new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                69,
                "updated",
                new BigDecimal("456.78")
        ));
    }

    @Test
    void returnsNotFoundWhenNoEventMatchesTheCompositeKey() throws Exception {
        when(service.update(any(DeviceEventRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device event not found"
                ));

        mockMvc.perform(put("/api/device-events")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Device event not found")));
    }

    @Test
    void rejectsMissingFieldsAndInvalidOrMissingTokens() throws Exception {
        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"DeviceId":"357370040159770"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.errors.recordType", is("RecordType is mandatory")));

        mockMvc.perform(put("/api/device-events")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"DeviceId":"357370040159770"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")));

        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "RecordType": "test",
                                  "DeviceId": "357370040159770",
                                  "EventDateTime": "05-12T05:09:48Z",
                                  "FieldA": 68,
                                  "FieldB": "test",
                                  "FieldC": 123.45
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.eventDateTime", is(
                        "EventDateTime must be a valid ISO-8601 date-time, for example 2014-05-12T05:09:48Z"
                )));

        mockMvc.perform(post("/api/device-events/echo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", is("Missing or invalid token")));

        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", "Bearer wrong-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/device-events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void enforcesStringLengthAndDecimalPrecisionLimits() throws Exception {
        DeviceEventRequest atLimits = new DeviceEventRequest(
                "R".repeat(50),
                "0".repeat(64),
                Instant.parse("2014-05-12T05:09:48Z"),
                68,
                "F".repeat(255),
                new BigDecimal("9999999999999.999999")
        );

        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atLimits)))
                .andExpect(status().isOk());

        assertInvalidPayload(new DeviceEventRequest(
                "R".repeat(51), "357370040159770", atLimits.eventDateTime(),
                68, "xxx", new BigDecimal("123.45")
        ));
        assertInvalidPayload(new DeviceEventRequest(
                "xxx", "0".repeat(65), atLimits.eventDateTime(),
                68, "xxx", new BigDecimal("123.45")
        ));
        assertInvalidPayload(new DeviceEventRequest(
                "xxx", "357370040159770", atLimits.eventDateTime(),
                68, "F".repeat(256), new BigDecimal("123.45")
        ));
        assertInvalidPayload(new DeviceEventRequest(
                "xxx", "357370040159770", atLimits.eventDateTime(),
                68, "xxx", new BigDecimal("10000000000000.000000")
        ));
        assertInvalidPayload(new DeviceEventRequest(
                "xxx", "357370040159770", atLimits.eventDateTime(),
                68, "xxx", new BigDecimal("123.1234567")
        ));

        verify(service).create(any(DeviceEventRequest.class));
    }

    @Test
    void returnsBadRequestForUnrecognizedPostPath() throws Exception {
        mockMvc.perform(post("/api/device-events/not-a-route")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PAYLOAD))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/device-events/events/echo")
                                .header("Authorization", TOKEN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(PAYLOAD))
                        .andExpect(status().isBadRequest());
    }

    private void assertInvalidPayload(DeviceEventRequest payload) throws Exception {
        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isBadRequest());
    }

    private DeviceEvent deviceEvent() {
        DeviceEvent event = new DeviceEvent();
        event.setId(1L);
        event.setRecordType("xxx");
        event.setDeviceId("357370040159770");
        event.setEventDateTime(Instant.parse("2014-05-12T05:09:48Z"));
        event.setFieldA(68);
        event.setFieldB("xxx");
        event.setFieldC(new BigDecimal("123.45"));
        event.setCreatedBy("device-client");
        event.setCreatedDate(Instant.parse("2020-01-01T00:00:00Z"));
        return event;
    }
}
