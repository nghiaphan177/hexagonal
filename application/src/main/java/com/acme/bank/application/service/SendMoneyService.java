package com.acme.bank.application.service;

import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.application.port.in.SendMoneyUseCase;
import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.application.port.out.DomainEventPublisher;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.MoneyTransferredEvent;
import com.acme.bank.domain.ThresholdExceededException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Use case CHUYỂN TIỀN — ví dụ điển hình về điều phối HAI aggregate trong một ranh giới giao dịch.
 *
 * <p>Quan sát: lớp này KHÔNG import gì thuộc web/sql/framework. Mọi phụ thuộc ra ngoài đều là
 * {@code port.out} (interface do chính application định nghĩa) và được TIÊM qua constructor.
 * Thời gian lấy từ {@link Clock} (test được). Đây là toàn bộ "bí mật" của khả năng kiểm thử cao.</p>
 *
 * <p>Trình tự: kiểm tra chính sách → tải 2 tài khoản → khoá → rút ở nguồn → khoá đích → nạp ở đích
 * → lưu hoạt động mới của cả hai → nhả khoá → phát sự kiện.</p>
 */
public class SendMoneyService implements SendMoneyUseCase {

    private final LoadAccountPort loadAccountPort;
    private final UpdateAccountStatePort updateAccountStatePort;
    private final AccountLock accountLock;
    private final DomainEventPublisher eventPublisher;
    private final MoneyTransferProperties properties;
    private final Clock clock;

    public SendMoneyService(LoadAccountPort loadAccountPort,
                            UpdateAccountStatePort updateAccountStatePort,
                            AccountLock accountLock,
                            DomainEventPublisher eventPublisher,
                            MoneyTransferProperties properties,
                            Clock clock) {
        this.loadAccountPort = Objects.requireNonNull(loadAccountPort);
        this.updateAccountStatePort = Objects.requireNonNull(updateAccountStatePort);
        this.accountLock = Objects.requireNonNull(accountLock);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.properties = Objects.requireNonNull(properties);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public boolean sendMoney(SendMoneyCommand command) {
        checkThreshold(command);

        LocalDateTime now = LocalDateTime.now(clock);

        Account source = loadAccountPort.loadAccount(command.sourceAccountId());
        Account target = loadAccountPort.loadAccount(command.targetAccountId());

        AccountId sourceId = source.getId();
        AccountId targetId = target.getId();

        accountLock.lockAccount(sourceId);
        if (!source.withdraw(command.money(), targetId, now)) {
            // Không đủ số dư: nhả khoá đã giữ rồi báo thất bại (kết quả nghiệp vụ bình thường).
            accountLock.releaseAccount(sourceId);
            return false;
        }

        accountLock.lockAccount(targetId);
        if (!target.deposit(command.money(), sourceId, now)) {
            accountLock.releaseAccount(sourceId);
            accountLock.releaseAccount(targetId);
            return false;
        }

        // "Commit": ghi xuống các hoạt động mới của cả hai tài khoản.
        updateAccountStatePort.updateActivities(source);
        updateAccountStatePort.updateActivities(target);

        accountLock.releaseAccount(sourceId);
        accountLock.releaseAccount(targetId);

        eventPublisher.publish(new MoneyTransferredEvent(sourceId, targetId, command.money(), now));
        return true;
    }

    private void checkThreshold(SendMoneyCommand command) {
        if (command.money().isGreaterThan(properties.maximumTransferThreshold())) {
            throw new ThresholdExceededException(properties.maximumTransferThreshold(), command.money());
        }
    }
}
