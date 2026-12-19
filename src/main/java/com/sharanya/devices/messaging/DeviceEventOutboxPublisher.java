package com.sharanya.devices.messaging;

import com.sharanya.devices.entity.DeviceEventOutbox;
import com.sharanya.devices.repository.DeviceEventOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeviceEventOutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(DeviceEventOutboxPublisher.class);

    private final DeviceEventOutboxRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public DeviceEventOutboxPublisher(
            DeviceEventOutboxRepository repository,
            RabbitTemplate rabbitTemplate
    ) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<DeviceEventOutbox> pending =
                repository.findByStatusOrderByCreatedAtAsc(
                        "PENDING",
                        PageRequest.of(0, 100)
                );

        for (DeviceEventOutbox outbox : pending) {
            try {
                outbox.incrementAttempts();
                repository.save(outbox);

                rabbitTemplate.convertAndSend(
                        RabbitMqConfig.EXCHANGE,
                        RabbitMqConfig.ROUTING_KEY,
                        outbox.getPayload()
                );

                outbox.markPublished();
                repository.save(outbox);
            } catch (RuntimeException exception) {
                log.warn(
                        "Could not publish outbox event id={}",
                        outbox.getId(),
                        exception
                );
            }
        }
    }
}
