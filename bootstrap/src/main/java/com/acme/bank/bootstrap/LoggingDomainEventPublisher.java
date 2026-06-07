package com.acme.bank.bootstrap;

import com.acme.bank.application.port.out.DomainEventPublisher;

/**
 * Cài đặt {@link DomainEventPublisher} đơn giản: in sự kiện ra console.
 *
 * <p>Trong sản phẩm thật, đây là chỗ bạn đẩy sự kiện vào Kafka/RabbitMQ, ghi outbox table,
 * gọi webhook... Application không hề biết — nó chỉ gọi {@code publish(event)}.</p>
 */
public class LoggingDomainEventPublisher implements DomainEventPublisher {

    @Override
    public void publish(Object event) {
        System.out.println("[DOMAIN EVENT] " + event);
    }
}
