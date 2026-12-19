package com.sharanya.devices.controller;

import com.sharanya.devices.service.DeviceEventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.sharanya.devices.repository.DeviceEventOutboxRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UnexpectedExceptionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeviceEventService service;

    @MockitoBean
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @MockitoBean
    private DeviceEventOutboxRepository outboxRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void databaseFailuresReturnGeneric500WithoutExposingExceptionDetails() throws Exception {
        doThrow(new DataAccessResourceFailureException("database connection refused"))
                .when(service)
                .create(any());

        mockMvc.perform(post("/api/device-events/echo")
                        .header("Authorization", "Bearer test-token-12345678")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "RecordType": "GPS",
                                  "DeviceId": "357370040159770",
                                  "EventDateTime": "2014-05-12T05:09:48Z",
                                  "FieldA": 68,
                                  "FieldB": "Active",
                                  "FieldC": 123.45
                                }
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status", is(500)))
                .andExpect(jsonPath("$.message", is("An unexpected error occurred")))
                .andExpect(jsonPath("$.message", not(containsString("database connection refused"))));
    }
}
