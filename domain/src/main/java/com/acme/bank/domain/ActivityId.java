package com.acme.bank.domain;

/** VALUE OBJECT: định danh của một bút toán {@link Activity} (khoá kỹ thuật do tầng lưu trữ cấp). */
public record ActivityId(long value) {
    public static ActivityId of(long value) {
        return new ActivityId(value);
    }
}
