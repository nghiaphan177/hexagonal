package com.acme.bank.domain;

import java.time.LocalDateTime;

/**
 * DOMAIN EVENT: "đã xảy ra một lần chuyển tiền thành công".
 *
 * <p>Sự kiện miền là dữ liệu thuần ở thì quá khứ (đã xảy ra rồi). Tầng application phát nó
 * qua một output port; adapter ngoài quyết định LÀM GÌ với nó (ghi log, đẩy Kafka, gửi email...).
 * Lõi nghiệp vụ không hề biết hạ tầng messaging tồn tại.</p>
 */
public record MoneyTransferredEvent(
        AccountId sourceAccountId,
        AccountId targetAccountId,
        Money money,
        LocalDateTime occurredAt) {
}
