package com.sharanya.devices.service;

import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.entity.DeviceEvent;
import com.sharanya.devices.exception.DuplicateDeviceEventException;
import com.sharanya.devices.repository.DeviceEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceEventServiceTest {

    @Test
    void createMapsRequestFieldsAndSavesTheEvent() {
        DeviceEventRepository repository = mock(DeviceEventRepository.class);
        when(repository.saveAndFlush(org.mockito.ArgumentMatchers.any(DeviceEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        DeviceEventService service = new DeviceEventServiceImpl(repository);

        DeviceEventRequest request = new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                68,
                "xxx",
                new BigDecimal("123.45")
        );

        service.create(request);

        verify(repository).existsByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        );
        ArgumentCaptor<DeviceEvent> eventCaptor = ArgumentCaptor.forClass(DeviceEvent.class);
        verify(repository).saveAndFlush(eventCaptor.capture());
        assertEquals(request.deviceId(), eventCaptor.getValue().getDeviceId());
        assertEquals(request.eventDateTime(), eventCaptor.getValue().getEventDateTime());
        assertEquals(request.fieldC(), eventCaptor.getValue().getFieldC());
    }

    @Test
    void doesNotSaveWhenTheBusinessKeyAlreadyExists() {
        DeviceEventRepository repository = mock(DeviceEventRepository.class);
        DeviceEventRequest request = new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                68,
                "xxx",
                new BigDecimal("123.45")
        );
        when(repository.existsByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        )).thenReturn(true);
        DeviceEventService service = new DeviceEventServiceImpl(repository);

        assertThrows(DuplicateDeviceEventException.class, () -> service.create(request));

        verify(repository, never()).save(any(DeviceEvent.class));
        verify(repository, never()).saveAndFlush(any(DeviceEvent.class));
    }

    @Test
    void simultaneousDuplicateMapsDatabaseConstraintToDuplicateException() {
        DeviceEventRepository repository = mock(DeviceEventRepository.class);
        DeviceEventRequest request = new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                68,
                "xxx",
                new BigDecimal("123.45")
        );
        when(repository.saveAndFlush(any(DeviceEvent.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));
        DeviceEventService service = new DeviceEventServiceImpl(repository);

        assertThrows(DuplicateDeviceEventException.class, () -> service.create(request));
    }

    @Test
    void updateFindsByCompositeKeyAndChangesOnlyMutableFields() {
        DeviceEventRepository repository = mock(DeviceEventRepository.class);
        DeviceEvent event = new DeviceEvent();
        event.setRecordType("xxx");
        event.setDeviceId("357370040159770");
        event.setEventDateTime(Instant.parse("2014-05-12T05:09:48Z"));
        event.setFieldA(68);
        event.setFieldB("old");
        event.setFieldC(new BigDecimal("123.45"));
        DeviceEventRequest request = new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                69,
                "updated",
                new BigDecimal("456.78")
        );
        when(repository.findByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        )).thenReturn(Optional.of(event));
        when(repository.save(event)).thenReturn(event);
        DeviceEventService service = new DeviceEventServiceImpl(repository);

        DeviceEvent result = service.update(request);

        verify(repository).findByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        );
        verify(repository).save(event);
        assertEquals("xxx", result.getRecordType());
        assertEquals("357370040159770", result.getDeviceId());
        assertEquals(Instant.parse("2014-05-12T05:09:48Z"), result.getEventDateTime());
        assertEquals(69, result.getFieldA());
        assertEquals("updated", result.getFieldB());
        assertEquals(new BigDecimal("456.78"), result.getFieldC());
    }

    @Test
    void updateReturnsNotFoundWhenCompositeKeyDoesNotMatch() {
        DeviceEventRepository repository = mock(DeviceEventRepository.class);
        DeviceEventRequest request = new DeviceEventRequest(
                "xxx",
                "357370040159770",
                Instant.parse("2014-05-12T05:09:48Z"),
                69,
                "updated",
                new BigDecimal("456.78")
        );
        when(repository.findByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        )).thenReturn(Optional.empty());
        DeviceEventService service = new DeviceEventServiceImpl(repository);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.update(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).save(any(DeviceEvent.class));
    }
}
