package com.acme.bank.bootstrap;

import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.domain.AccountId;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Cài đặt {@link AccountLock} bằng khoá trong tiến trình (mỗi tài khoản một {@link ReentrantLock}).
 *
 * <p>Đây là một "driven adapter" cho mối bận tâm KHOÁ. Trong hệ phân tán, bạn sẽ thay bằng khoá
 * phân tán (Redis/Zookeeper) hoặc {@code SELECT ... FOR UPDATE} — application không đổi vì chỉ
 * phụ thuộc interface {@link AccountLock}.</p>
 */
public class InMemoryAccountLock implements AccountLock {

    private final Map<AccountId, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Override
    public void lockAccount(AccountId accountId) {
        locks.computeIfAbsent(accountId, k -> new ReentrantLock()).lock();
    }

    @Override
    public void releaseAccount(AccountId accountId) {
        ReentrantLock lock = locks.get(accountId);
        if (lock != null && lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }
}
