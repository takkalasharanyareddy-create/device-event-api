package com.sharanya.devices.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "device_event_outbox")
@Getter
@NoArgsConstructor
public class DeviceEventOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, columnDefinition = "CLOB")
    private String payload;

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant publishedAt;

    public DeviceEventOutbox(String eventType, String payload) {
        this.eventType = eventType;
        this.payload = payload;
    }

    public void markPublished() {
        this.status = "PUBLISHED";
        this.publishedAt = Instant.now();
    }

    public void incrementAttempts() {
        this.attempts++;
    }
}
