package com.acme.bank.application.service;

import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.application.port.out.DomainEventPublisher;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.ActivityWindow;
import com.acme.bank.domain.Money;
import com.acme.bank.domain.MoneyTransferredEvent;
import com.acme.bank.domain.ThresholdExceededException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test use case bằng FAKE TỰ VIẾT — KHÔNG cần thư viện mock.
 *
 * <p>Đây là minh chứng mạnh nhất cho giá trị của Ports &amp; Adapters: vì mọi phụ thuộc ra ngoài
 * đều là interface (output port), ta thay chúng bằng cài đặt giả siêu nhẹ ngay trong test.
 * Use case chạy thật, nhanh như test đơn vị, không cần Spring/DB/web.</p>
 */
@DisplayName("SendMoneyService — kiểm thử use case bằng fake (không framework)")
class SendMoneyServiceTest {

    // ---- FAKES: cài đặt giả của các output port ----

    /** Một class fake có thể cài đặt NHIỀU port hẹp (đúng tinh thần Interface Segregation). */
    static class InMemoryAccounts implements LoadAccountPort, UpdateAccountStatePort {
        final Map<AccountId, Account> store = new HashMap<>();
        int updateCount = 0;

        @Override
        public Account loadAccount(AccountId accountId) {
            Account account = store.get(accountId);
            if (account == null) {
                throw new AccountNotFoundException(accountId);
            }
            return account; // trả về CÙNG instance — withdraw/deposit sửa tại chỗ, mô phỏng đúng RAM store
        }

        @Override
        public void updateActivities(Account account) {
            updateCount++; // trạng thái đã thay đổi in-place; ở đây chỉ đếm để kiểm chứng
        }

        void seed(Account account) {
            store.put(account.getId(), account);
        }
    }

    static class RecordingLock implements AccountLock {
        final List<AccountId> locked = new ArrayList<>();
        final List<AccountId> released = new ArrayList<>();

        @Override public void lockAccount(AccountId accountId) { locked.add(accountId); }
        @Override public void releaseAccount(AccountId accountId) { released.add(accountId); }
    }

    static class RecordingPublisher implements DomainEventPublisher {
        final List<Object> events = new ArrayList<>();
        @Override public void publish(Object event) { events.add(event); }
    }

    // ---- Cố định thời gian để test TẤT ĐỊNH ----
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final RecordingLock lock = new RecordingLock();
    private final RecordingPublisher publisher = new RecordingPublisher();

    private SendMoneyService newService(long thresholdMax) {
        return new SendMoneyService(accounts, accounts, lock, publisher,
                new MoneyTransferProperties(Money.of(thresholdMax)), fixedClock);
    }

    private Account account(long id, long balance) {
        return Account.withId(AccountId.of(id), Money.of(balance), new ActivityWindow());
    }

    @Test
    void chuyen_tien_thanh_cong_ghi_hoat_dong_va_phat_su_kien() {
        accounts.seed(account(1, 100));
        accounts.seed(account(2, 0));

        boolean ok = newService(1000)
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(40)));

        assertThat(ok).isTrue();
        assertThat(accounts.loadAccount(AccountId.of(1)).calculateBalance()).isEqualTo(Money.of(60));
        assertThat(accounts.loadAccount(AccountId.of(2)).calculateBalance()).isEqualTo(Money.of(40));
        assertThat(accounts.updateCount).isEqualTo(2);                       // lưu cả 2 tài khoản
        assertThat(publisher.events).hasSize(1)
                .first().isInstanceOf(MoneyTransferredEvent.class);
        assertThat(lock.released).containsExactlyInAnyOrder(AccountId.of(1), AccountId.of(2)); // nhả hết khoá
    }

    @Test
    void khong_du_tien_tra_ve_false_khong_persist_khong_phat_su_kien() {
        accounts.seed(account(1, 10));
        accounts.seed(account(2, 0));

        boolean ok = newService(1000)
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(40)));

        assertThat(ok).isFalse();
        assertThat(accounts.updateCount).isZero();
        assertThat(publisher.events).isEmpty();
        assertThat(lock.released).contains(AccountId.of(1)); // khoá nguồn vẫn được nhả
    }

    @Test
    void vuot_nguong_nem_exception_va_chua_dung_toi_kho_du_lieu() {
        accounts.seed(account(1, 1_000_000));
        accounts.seed(account(2, 0));

        assertThatThrownBy(() -> newService(1000)
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(5000))))
                .isInstanceOf(ThresholdExceededException.class);

        assertThat(accounts.updateCount).isZero();
        assertThat(publisher.events).isEmpty();
    }

    @Test
    void tai_khoan_khong_ton_tai_nem_AccountNotFoundException() {
        accounts.seed(account(2, 0)); // chỉ có tài khoản đích

        assertThatThrownBy(() -> newService(1000)
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(10))))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
