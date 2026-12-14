package com.teletrac.deviceevent.service;

import com.teletrac.deviceevent.dto.DeviceEventRequest;
import com.teletrac.deviceevent.entity.DeviceEvent;
import com.teletrac.deviceevent.exception.DuplicateDeviceEventException;
import com.teletrac.deviceevent.repository.DeviceEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class DeviceEventServiceImpl implements DeviceEventService {

    private final DeviceEventRepository repository;

    public DeviceEventServiceImpl(DeviceEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public DeviceEvent create(DeviceEventRequest request) {
        boolean duplicate = repository.existsByDeviceIdAndRecordTypeAndEventDateTime(
                request.deviceId(),
                request.recordType(),
                request.eventDateTime()
        );
        if (duplicate) {
            throw new DuplicateDeviceEventException(
                    "Device event already exists for DeviceId: "
                            + request.deviceId()
            );
        }
        return repository.save(toEntity(request));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceEvent> findAll() {
        return repository.findAll();
    }

    @Override
    public DeviceEvent update(DeviceEventRequest request) {
        DeviceEvent event = repository.findByDeviceIdAndRecordTypeAndEventDateTime(
                        request.deviceId(),
                        request.recordType(),
                        request.eventDateTime()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device event not found"
                ));

        event.setFieldA(request.fieldA());
        event.setFieldB(request.fieldB());
        event.setFieldC(request.fieldC());
        return repository.save(event);
    }

    private DeviceEvent toEntity(DeviceEventRequest request) {
        DeviceEvent event = new DeviceEvent();
        copyFields(request, event);
        return event;
    }

    private void copyFields(DeviceEventRequest request, DeviceEvent event) {
        event.setRecordType(request.recordType());
        event.setDeviceId(request.deviceId());
        event.setEventDateTime(request.eventDateTime());
        event.setFieldA(request.fieldA());
        event.setFieldB(request.fieldB());
        event.setFieldC(request.fieldC());
    }
}
