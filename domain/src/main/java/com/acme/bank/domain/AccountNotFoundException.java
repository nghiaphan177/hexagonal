package com.acme.bank.domain;

/**
 * Không tìm thấy tài khoản. Là một điều kiện CÓ NGHĨA NGHIỆP VỤ, nên đặt ở domain
 * (không phải "lỗi kỹ thuật SQL"). Adapter inbound sẽ dịch nó sang 404/thông báo phù hợp.
 */
public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(AccountId id) {
        super("Không tìm thấy tài khoản có id = " + id.value());
    }
}
