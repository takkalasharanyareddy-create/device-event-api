package com.teletrac.deviceevent.repository;

import com.teletrac.deviceevent.entity.DeviceEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface DeviceEventRepository extends JpaRepository<DeviceEvent, Long> {

    boolean existsByDeviceIdAndRecordTypeAndEventDateTime(
            String deviceId,
            String recordType,
            Instant eventDateTime
    );

    Optional<DeviceEvent> findByDeviceIdAndRecordTypeAndEventDateTime(
            String deviceId,
            String recordType,
            Instant eventDateTime
    );
}
