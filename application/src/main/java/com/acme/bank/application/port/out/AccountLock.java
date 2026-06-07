package com.acme.bank.application.port.out;

import com.acme.bank.domain.AccountId;

/**
 * OUTPUT PORT: khoá/nhả tài khoản trong lúc thao tác (chống cập nhật đồng thời gây sai số dư).
 *
 * <p>"Khoá" là chi tiết HẠ TẦNG: có thể là khoá trong RAM, {@code SELECT ... FOR UPDATE} của DB,
 * hay khoá phân tán (Redis/Zookeeper). Application chỉ cần KHÁI NIỆM khoá, không cần biết cơ chế.
 * Đây là ví dụ điển hình về việc đưa một mối bận tâm kỹ thuật ra sau một port.</p>
 */
public interface AccountLock {
    void lockAccount(AccountId accountId);
    void releaseAccount(AccountId accountId);
}
