package com.acme.bank.application.port.out;

/**
 * OUTPUT PORT: phát một sự kiện miền ra thế giới bên ngoài.
 *
 * <p>Application chỉ biết "phát đi"; adapter quyết định ĐÍCH ĐẾN (ghi log, message broker Kafka/Rabbit,
 * outbox table, webhook...). Tham số là {@code Object} cho đơn giản trong dự án học; ở hệ thống thật
 * thường có marker interface {@code DomainEvent} hoặc generic {@code <E>} để chặt chẽ kiểu hơn.</p>
 */
public interface DomainEventPublisher {
    void publish(Object event);
}
