package com.sharanya.devices.repository;

import com.sharanya.devices.entity.DeviceEventOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeviceEventOutboxRepository extends JpaRepository<DeviceEventOutbox, Long> {
    List<DeviceEventOutbox> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);
}
