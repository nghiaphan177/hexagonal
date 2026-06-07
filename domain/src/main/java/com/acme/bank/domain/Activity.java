package com.acme.bank.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Một BÚT TOÁN (ledger entry): tiền dịch chuyển {@code source → target},
 * được ghi vào sổ của {@code ownerAccountId}.
 *
 * <p>Hai bài học gói trong lớp nhỏ này:</p>
 * <ol>
 *   <li><b>Không tự sinh thời gian.</b> {@code timestamp} luôn được TRUYỀN vào. Lõi nghiệp vụ
 *       không bao giờ gọi {@code LocalDateTime.now()} — thời gian là một "phụ thuộc bên ngoài",
 *       tầng application cấp qua {@link java.time.Clock} (test được, tất định).</li>
 *   <li><b>id == null nghĩa là "chưa lưu".</b> Hoạt động mới chưa có khoá DB; adapter persistence
 *       sẽ gán id khi ghi xuống. Domain không quan tâm id sinh ra thế nào.</li>
 * </ol>
 */
public record Activity(
        ActivityId id,                 // nullable: null = bút toán mới, chưa persist
        AccountId ownerAccountId,
        AccountId sourceAccountId,
        AccountId targetAccountId,
        LocalDateTime timestamp,
        Money money) {

    public Activity {
        Objects.requireNonNull(ownerAccountId, "ownerAccountId");
        Objects.requireNonNull(sourceAccountId, "sourceAccountId");
        Objects.requireNonNull(targetAccountId, "targetAccountId");
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(money, "money");
        // id CỐ Ý cho phép null.
    }

    /** Tạo bút toán MỚI (chưa có id — sẽ được tầng lưu trữ cấp khi persist). */
    public static Activity newActivity(AccountId owner, AccountId source, AccountId target,
                                       LocalDateTime when, Money money) {
        return new Activity(null, owner, source, target, when, money);
    }

    public boolean hasId() {
        return id != null;
    }
}
