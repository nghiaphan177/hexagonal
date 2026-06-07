package com.acme.bank.application.port.in;

import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;

import java.util.Objects;

/**
 * SELF-VALIDATING COMMAND: dữ liệu đầu vào của use case chuyển tiền, TỰ kiểm tra hợp lệ
 * ngay tại constructor.
 *
 * <p>Ý nghĩa kiến trúc: ràng buộc đầu vào (input validation) được chốt ngay ở BIÊN của tầng
 * application. Nhờ vậy thân use case ({@code SendMoneyService}) có thể GIẢ ĐỊNH dữ liệu đã sạch,
 * không phải rải rác các lệnh kiểm tra null/â m. Đây KHÁC với bất biến nghiệp vụ (do Aggregate gác).</p>
 */
public record SendMoneyCommand(AccountId sourceAccountId, AccountId targetAccountId, Money money) {

    public SendMoneyCommand {
        Objects.requireNonNull(sourceAccountId, "sourceAccountId");
        Objects.requireNonNull(targetAccountId, "targetAccountId");
        Objects.requireNonNull(money, "money");
        if (!money.isPositive()) {
            throw new IllegalArgumentException("Số tiền chuyển phải lớn hơn 0");
        }
        if (sourceAccountId.equals(targetAccountId)) {
            throw new IllegalArgumentException("Tài khoản nguồn và đích không được trùng nhau");
        }
    }
}
