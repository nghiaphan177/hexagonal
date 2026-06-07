package com.acme.bank.adapter.out.persistence.jdbc;

import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test tích hợp adapter với H2 thật (in-memory). Mỗi test một DB riêng (tên duy nhất) để cách ly.
 * Chú ý: test KHÔNG import class H2 nào — driver tự nạp qua ServiceLoader khi thấy URL jdbc:h2.
 */
class JdbcAccountPersistenceAdapterTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 9, 0);

    private DataSource dataSource;
    private JdbcAccountPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:bank_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1";
        dataSource = new JdbcUrlDataSource(url);
        JdbcSchema.initialize(dataSource);
        JdbcSchema.seedAccount(dataSource, 1, 100);
        JdbcSchema.seedAccount(dataSource, 2, 0);
        adapter = new JdbcAccountPersistenceAdapter(dataSource);
    }

    @Test
    void nap_tai_khoan_da_seed() {
        assertThat(adapter.loadAccount(AccountId.of(1)).calculateBalance()).isEqualTo(Money.of(100));
        assertThat(adapter.loadAccount(AccountId.of(2)).calculateBalance()).isEqualTo(Money.ZERO);
    }

    @Test
    void ghi_hoat_dong_moi_va_nap_lai() {
        Account source = adapter.loadAccount(AccountId.of(1));
        source.withdraw(Money.of(40), AccountId.of(2), T);
        adapter.updateActivities(source);

        Account target = adapter.loadAccount(AccountId.of(2));
        target.deposit(Money.of(40), AccountId.of(1), T);
        adapter.updateActivities(target);

        assertThat(adapter.loadAccount(AccountId.of(1)).calculateBalance()).isEqualTo(Money.of(60));
        assertThat(adapter.loadAccount(AccountId.of(2)).calculateBalance()).isEqualTo(Money.of(40));
    }

    @Test
    void tai_khoan_khong_ton_tai_nem_exception() {
        assertThatThrownBy(() -> adapter.loadAccount(AccountId.of(999)))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
