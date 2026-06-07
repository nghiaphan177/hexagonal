package com.acme.bank.application.service;

import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;

import java.util.Objects;

/**
 * Use case (QUERY) ĐỌC SỐ DƯ. Mỏng nhưng vẫn đi qua port — giữ nhất quán kiến trúc.
 * Khi cần tối ưu đọc, đây là chỗ có thể thay bằng read-model riêng mà không ảnh hưởng phía ghi.
 */
public class GetAccountBalanceService implements GetAccountBalanceQuery {

    private final LoadAccountPort loadAccountPort;

    public GetAccountBalanceService(LoadAccountPort loadAccountPort) {
        this.loadAccountPort = Objects.requireNonNull(loadAccountPort);
    }

    @Override
    public Money getAccountBalance(AccountId accountId) {
        return loadAccountPort.loadAccount(accountId).calculateBalance();
    }
}
