package com.acme.bank.application.port.in;

import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;

/**
 * INPUT PORT (QUERY side của CQRS): đọc số dư hiện tại của một tài khoản.
 *
 * <p>Tách riêng khỏi các lệnh ghi: query không thay đổi trạng thái, không phát sự kiện, không cần khoá.
 * Khi hệ thống lớn lên, phía query có thể tối ưu độc lập (read model, view, cache...) mà không
 * đụng tới phía command.</p>
 */
public interface GetAccountBalanceQuery {
    Money getAccountBalance(AccountId accountId);
}
