package com.acme.bank.application.port.in;

import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;

import java.util.Objects;

/** Command nạp tiền (tiền từ "thế giới bên ngoài" vào một tài khoản). Tự kiểm tra hợp lệ. */
public record DepositCommand(AccountId accountId, Money money) {

    public DepositCommand {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(money, "money");
        if (!money.isPositive()) {
            throw new IllegalArgumentException("Số tiền nạp phải lớn hơn 0");
        }
    }
}
