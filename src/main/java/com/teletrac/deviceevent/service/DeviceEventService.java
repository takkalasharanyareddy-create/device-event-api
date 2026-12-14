package com.teletrac.deviceevent.service;

import com.teletrac.deviceevent.dto.DeviceEventRequest;
import com.teletrac.deviceevent.entity.DeviceEvent;

import java.util.List;

public interface DeviceEventService {

    DeviceEvent create(DeviceEventRequest request);

    List<DeviceEvent> findAll();

    DeviceEvent update(DeviceEventRequest request);
}
