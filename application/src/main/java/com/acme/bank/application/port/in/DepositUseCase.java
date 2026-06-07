package com.acme.bank.application.port.in;

/**
 * INPUT PORT: nạp tiền vào một tài khoản.
 *
 * <p>Tương phản có chủ đích với {@link SendMoneyUseCase}: đây là lệnh trên MỘT aggregate
 * (đơn giản, không cần khoá hai tài khoản), còn chuyển tiền là điều phối HAI aggregate.</p>
 */
public interface DepositUseCase {
    void deposit(DepositCommand command);
}
