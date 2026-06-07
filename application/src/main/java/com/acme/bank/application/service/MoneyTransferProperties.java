package com.acme.bank.application.service;

import com.acme.bank.domain.Money;

import java.util.Objects;

/**
 * CHÍNH SÁCH cấu hình cho việc chuyển tiền (ngưỡng tối đa mỗi lần).
 *
 * <p>Là một giá trị được TIÊM VÀO lúc ráp hệ thống, không phải đọc từ biến static/môi trường
 * bên trong service. Nhờ vậy: (1) test bơm ngưỡng tuỳ ý; (2) nguồn cấu hình (file, env, Spring
 * {@code @ConfigurationProperties}...) là việc của adapter/bootstrap, không phải của lõi.</p>
 */
public record MoneyTransferProperties(Money maximumTransferThreshold) {

    public MoneyTransferProperties {
        Objects.requireNonNull(maximumTransferThreshold, "maximumTransferThreshold");
    }

    /** Ngưỡng mặc định tiện cho demo/test. */
    public static MoneyTransferProperties withDefaultThreshold() {
        return new MoneyTransferProperties(Money.of(1_000_000L));
    }
}
