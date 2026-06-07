package com.acme.bank.application.service;

import com.acme.bank.application.port.in.DepositCommand;
import com.acme.bank.application.port.in.DepositUseCase;
import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Use case NẠP TIỀN — phiên bản đơn aggregate (đối chiếu với {@link SendMoneyService}).
 * Nguồn tiền là {@link AccountId#EXTERNAL} (thế giới bên ngoài).
 */
public class DepositService implements DepositUseCase {

    private final LoadAccountPort loadAccountPort;
    private final UpdateAccountStatePort updateAccountStatePort;
    private final AccountLock accountLock;
    private final Clock clock;

    public DepositService(LoadAccountPort loadAccountPort,
                          UpdateAccountStatePort updateAccountStatePort,
                          AccountLock accountLock,
                          Clock clock) {
        this.loadAccountPort = Objects.requireNonNull(loadAccountPort);
        this.updateAccountStatePort = Objects.requireNonNull(updateAccountStatePort);
        this.accountLock = Objects.requireNonNull(accountLock);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void deposit(DepositCommand command) {
        LocalDateTime now = LocalDateTime.now(clock);
        Account account = loadAccountPort.loadAccount(command.accountId());

        accountLock.lockAccount(command.accountId());
        account.deposit(command.money(), AccountId.EXTERNAL, now);
        updateAccountStatePort.updateActivities(account);
        accountLock.releaseAccount(command.accountId());
    }
}
