package com.acme.bank.adapter.out.persistence.inmemory;

import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Activity;
import com.acme.bank.domain.ActivityId;
import com.acme.bank.domain.ActivityWindow;
import com.acme.bank.domain.Money;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bản lưu trữ RAM. MỘT class cài đặt HAI port hẹp — minh hoạ Interface Segregation.
 *
 * <p>Lưu ý: dùng các bản ghi {@code Stored...} làm "mô hình lưu trữ" riêng, KHÔNG lưu thẳng
 * đối tượng {@link Account}. Mỗi lần {@code loadAccount} dựng lại một {@code Account} mới từ dữ liệu
 * thô — mô phỏng đúng vòng đời nạp/sửa/ghi của một kho dữ liệu thật (giống hệt bản JDBC).</p>
 */
public class InMemoryAccountPersistenceAdapter implements LoadAccountPort, UpdateAccountStatePort {

    private record StoredActivity(long id, long owner, long source, long target,
                                  java.time.LocalDateTime timestamp, long amount) { }

    private static final class StoredAccount {
        final long baselineBalance;
        final List<StoredActivity> activities = new ArrayList<>();
        StoredAccount(long baselineBalance) { this.baselineBalance = baselineBalance; }
    }

    private final Map<Long, StoredAccount> accounts = new ConcurrentHashMap<>();
    private final AtomicLong activityIdSequence = new AtomicLong(0);

    /** Tiện ích để bootstrap/test nạp sẵn tài khoản. */
    public void seedAccount(long id, long baselineBalance) {
        accounts.put(id, new StoredAccount(baselineBalance));
    }

    @Override
    public Account loadAccount(AccountId accountId) {
        StoredAccount stored = accounts.get(accountId.value());
        if (stored == null) {
            throw new AccountNotFoundException(accountId);
        }
        List<Activity> domainActivities = stored.activities.stream()
                .map(InMemoryAccountPersistenceAdapter::toDomain)
                .toList();
        return Account.withId(accountId, Money.of(stored.baselineBalance), new ActivityWindow(domainActivities));
    }

    @Override
    public void updateActivities(Account account) {
        StoredAccount stored = accounts.get(account.getId().value());
        if (stored == null) {
            throw new AccountNotFoundException(account.getId());
        }
        for (Activity activity : account.getActivityWindow().getActivities()) {
            if (!activity.hasId()) { // chỉ ghi bút toán MỚI
                stored.activities.add(new StoredActivity(
                        activityIdSequence.incrementAndGet(),
                        activity.ownerAccountId().value(),
                        activity.sourceAccountId().value(),
                        activity.targetAccountId().value(),
                        activity.timestamp(),
                        activity.money().amount().longValueExact()));
            }
        }
    }

    private static Activity toDomain(StoredActivity s) {
        return new Activity(
                ActivityId.of(s.id()),
                AccountId.of(s.owner()),
                AccountId.of(s.source()),
                AccountId.of(s.target()),
                s.timestamp(),
                Money.of(s.amount()));
    }
}
