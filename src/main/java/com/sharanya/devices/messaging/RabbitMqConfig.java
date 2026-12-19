package com.sharanya.devices.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EXCHANGE = "device-events.exchange";
    public static final String QUEUE = "device-events.created";
    public static final String ROUTING_KEY = "device.event.created";

    @Bean
    public DirectExchange deviceEventsExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue deviceEventsQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Binding deviceEventsBinding(
            Queue deviceEventsQueue,
            DirectExchange deviceEventsExchange
    ) {
        return BindingBuilder.bind(deviceEventsQueue)
                .to(deviceEventsExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
