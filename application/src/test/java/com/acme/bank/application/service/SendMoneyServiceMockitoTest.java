package com.acme.bank.application.service;

import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.application.port.out.DomainEventPublisher;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.ActivityWindow;
import com.acme.bank.domain.Money;
import com.acme.bank.domain.MoneyTransferredEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cùng use case, nhưng test bằng MOCKITO — phong cách phổ biến ở doanh nghiệp.
 *
 * <p>So với {@link SendMoneyServiceTest} (fake tự viết): Mockito ngắn gọn hơn khi chỉ cần
 * "stub trả về X" và "verify đã gọi Y". Fake hợp khi cần hành vi giả có trạng thái thật.
 * Điểm chung: cả hai chỉ làm được DỄ DÀNG là nhờ output port đều là interface.</p>
 */
@DisplayName("SendMoneyService — cùng use case, kiểm thử bằng Mockito")
class SendMoneyServiceMockitoTest {

    private final LoadAccountPort loadAccountPort = mock(LoadAccountPort.class);
    private final UpdateAccountStatePort updateAccountStatePort = mock(UpdateAccountStatePort.class);
    private final AccountLock accountLock = mock(AccountLock.class);
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    private final SendMoneyService service = new SendMoneyService(
            loadAccountPort, updateAccountStatePort, accountLock, eventPublisher,
            new MoneyTransferProperties(Money.of(1000)), clock);

    private Account account(long id, long balance) {
        return Account.withId(AccountId.of(id), Money.of(balance), new ActivityWindow());
    }

    @Test
    void chuyen_tien_thanh_cong() {
        Account source = account(1, 100);
        Account target = account(2, 0);
        when(loadAccountPort.loadAccount(AccountId.of(1))).thenReturn(source);
        when(loadAccountPort.loadAccount(AccountId.of(2))).thenReturn(target);

        boolean ok = service.sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(40)));

        assertThat(ok).isTrue();
        assertThat(source.calculateBalance()).isEqualTo(Money.of(60));
        assertThat(target.calculateBalance()).isEqualTo(Money.of(40));
        verify(updateAccountStatePort).updateActivities(source);
        verify(updateAccountStatePort).updateActivities(target);
        verify(eventPublisher).publish(any(MoneyTransferredEvent.class));
        verify(accountLock).releaseAccount(AccountId.of(1));
        verify(accountLock).releaseAccount(AccountId.of(2));
    }

    @Test
    void khong_du_tien_thi_khong_persist() {
        when(loadAccountPort.loadAccount(AccountId.of(1))).thenReturn(account(1, 10));
        when(loadAccountPort.loadAccount(AccountId.of(2))).thenReturn(account(2, 0));

        boolean ok = service.sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(40)));

        assertThat(ok).isFalse();
        verify(updateAccountStatePort, never()).updateActivities(any());
        verify(eventPublisher, never()).publish(any());
    }
}
