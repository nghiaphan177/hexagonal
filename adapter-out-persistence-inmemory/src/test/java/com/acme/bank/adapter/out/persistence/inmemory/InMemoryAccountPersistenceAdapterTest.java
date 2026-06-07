package com.acme.bank.adapter.out.persistence.inmemory;

import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryAccountPersistenceAdapterTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 9, 0);

    @Test
    void nap_sua_ghi_roi_nap_lai_phan_anh_dung_so_du() {
        InMemoryAccountPersistenceAdapter adapter = new InMemoryAccountPersistenceAdapter();
        adapter.seedAccount(1, 100);

        Account account = adapter.loadAccount(AccountId.of(1));
        assertThat(account.calculateBalance()).isEqualTo(Money.of(100));

        account.withdraw(Money.of(30), AccountId.of(2), T);
        adapter.updateActivities(account);

        // Nạp LẠI từ kho ⇒ chứng minh trạng thái đã được ghi xuống, không phải còn trong RAM của object cũ.
        assertThat(adapter.loadAccount(AccountId.of(1)).calculateBalance()).isEqualTo(Money.of(70));
    }

    @Test
    void chi_ghi_hoat_dong_moi_khong_ghi_trung() {
        InMemoryAccountPersistenceAdapter adapter = new InMemoryAccountPersistenceAdapter();
        adapter.seedAccount(1, 100);

        Account a1 = adapter.loadAccount(AccountId.of(1));
        a1.withdraw(Money.of(10), AccountId.of(2), T);
        adapter.updateActivities(a1);

        // Lần 2: nạp lại (hoạt động cũ đã có id) rồi lưu mà không thêm gì ⇒ không nhân đôi.
        Account a2 = adapter.loadAccount(AccountId.of(1));
        adapter.updateActivities(a2);

        assertThat(adapter.loadAccount(AccountId.of(1)).calculateBalance()).isEqualTo(Money.of(90));
    }

    @Test
    void tai_khoan_khong_ton_tai_nem_exception() {
        InMemoryAccountPersistenceAdapter adapter = new InMemoryAccountPersistenceAdapter();
        assertThatThrownBy(() -> adapter.loadAccount(AccountId.of(404)))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
