package com.acme.bank.application.port.out;

import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;

/**
 * OUTPUT PORT: nạp một {@link Account} (kèm cửa sổ hoạt động) từ kho lưu trữ.
 *
 * <p>Chú ý: trả về MÔ HÌNH MIỀN ({@code Account}), không phải "entity JPA" hay "row".
 * Adapter có trách nhiệm dịch từ mô hình lưu trữ sang mô hình miền (mapping), để chi tiết
 * công nghệ không "rò rỉ" vào trong lõi.</p>
 */
public interface LoadAccountPort {

    /**
     * @throws com.acme.bank.domain.AccountNotFoundException nếu không tồn tại tài khoản với id này.
     */
    Account loadAccount(AccountId accountId);
}
