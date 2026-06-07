package com.acme.bank.application.port.out;

import com.acme.bank.domain.Account;

/**
 * OUTPUT PORT: lưu lại trạng thái mới của tài khoản.
 *
 * <p>Hợp đồng: chỉ ghi xuống những {@link com.acme.bank.domain.Activity} MỚI (id == null).
 * Đặt tên theo Ý ĐỊNH ({@code updateActivities}) thay vì theo kỹ thuật ({@code save}) — port nói
 * ngôn ngữ của application, không phải ngôn ngữ của ORM.</p>
 */
public interface UpdateAccountStatePort {
    void updateActivities(Account account);
}
