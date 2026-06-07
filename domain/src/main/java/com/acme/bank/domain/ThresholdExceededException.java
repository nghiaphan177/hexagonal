package com.acme.bank.domain;

/**
 * Vi phạm CHÍNH SÁCH: số tiền chuyển vượt ngưỡng tối đa cho phép.
 *
 * <p>Khác với "không đủ số dư" (kết quả bình thường ⇒ trả về false), vượt ngưỡng là vi phạm
 * một quy tắc cứng nên biểu diễn bằng exception để dừng luồng ngay và buộc nơi gọi xử lý.</p>
 */
public class ThresholdExceededException extends RuntimeException {
    public ThresholdExceededException(Money threshold, Money actual) {
        super("Số tiền chuyển (" + actual.amount() + ") vượt ngưỡng tối đa cho phép ("
                + threshold.amount() + ")");
    }
}
