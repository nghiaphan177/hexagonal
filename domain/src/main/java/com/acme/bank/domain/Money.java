package com.acme.bank.domain;

import java.math.BigInteger;
import java.util.Objects;

/**
 * VALUE OBJECT: số tiền (đơn vị nhỏ nhất; bỏ qua tiền tệ cho gọn).
 *
 * <p>Đặc tính của một Value Object chuẩn:
 * <ul>
 *   <li><b>Bất biến (immutable)</b>: mọi phép toán trả về {@code Money} MỚI.</li>
 *   <li><b>So sánh theo GIÁ TRỊ</b>: {@code record} tự sinh equals/hashCode đúng.</li>
 *   <li><b>Không có định danh</b>: hai Money 100đ là như nhau, không phân biệt "cái nào".</li>
 * </ul>
 * Dùng {@link BigInteger} để tránh sai số dấu phẩy động và tràn số.</p>
 *
 * <p>Bài học: bọc kiểu nguyên thuỷ (long) vào Value Object giúp tránh "primitive obsession"
 * và đưa quy tắc (vd cộng/trừ tiền) về đúng nơi nó thuộc về.</p>
 */
public record Money(BigInteger amount) {

    public static final Money ZERO = Money.of(0L);

    public Money {
        Objects.requireNonNull(amount, "amount không được null");
    }

    public static Money of(long value) {
        return new Money(BigInteger.valueOf(value));
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isPositiveOrZero() {
        return amount.signum() >= 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public boolean isGreaterThan(Money other) {
        return amount.compareTo(other.amount) > 0;
    }

    public boolean isGreaterThanOrEqualTo(Money other) {
        return amount.compareTo(other.amount) >= 0;
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
    }

    public Money negate() {
        return new Money(amount.negate());
    }
}
