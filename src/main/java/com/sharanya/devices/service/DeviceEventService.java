package com.sharanya.devices.service;

import com.sharanya.devices.dto.DeviceEventRequest;
import com.sharanya.devices.entity.DeviceEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DeviceEventService {

    DeviceEvent create(DeviceEventRequest request);

    Page<DeviceEvent> findAll(Pageable pageable);

    DeviceEvent update(DeviceEventRequest request);
}
