package com.sharanya.devices.service;

import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.entity.DeviceEvent;
import com.sharanya.devices.exception.DuplicateDeviceEventException;
import com.sharanya.devices.repository.DeviceEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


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
        try {
            return repository.saveAndFlush(toEntity(request));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateDeviceEventException(
                    "Device event already exists for DeviceId: "
                            + request.deviceId()
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DeviceEvent> findAll(Pageable pageable) {
        return repository.findAll(pageable);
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
        event.setRecordType(request.recordType());
        event.setDeviceId(request.deviceId());
        event.setEventDateTime(request.eventDateTime());
        event.setFieldA(request.fieldA());
        event.setFieldB(request.fieldB());
        event.setFieldC(request.fieldC());
        return event;
    }
}
