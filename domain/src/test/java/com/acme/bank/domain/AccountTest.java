package com.acme.bank.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test thuần lõi nghiệp vụ: KHÔNG Spring, KHÔNG mock, KHÔNG DB. Chỉ {@code new Account(...)}.
 * Tốc độ ~mili-giây. Đây là phần thưởng trực tiếp của việc giữ domain độc lập công nghệ.
 */
@DisplayName("Account — Aggregate gác cổng bất biến số dư")
class AccountTest {

    private static final AccountId A = AccountId.of(1);
    private static final AccountId B = AccountId.of(2);
    private static final LocalDateTime T = LocalDateTime.of(2026, 1, 1, 9, 0);

    private Account accountWithBalance(long baseline) {
        return Account.withId(A, Money.of(baseline), new ActivityWindow());
    }

    @Test
    void so_du_bang_baseline_cong_phat_sinh_trong_cua_so() {
        Account a = Account.withId(A, Money.of(100), new ActivityWindow(
                Activity.newActivity(A, B, A, T, Money.of(50)),   // +50 VÀO A (target == A)
                Activity.newActivity(A, A, B, T, Money.of(20))    // -20 RA khỏi A (source == A)
        ));
        assertThat(a.calculateBalance()).isEqualTo(Money.of(130)); // 100 + 50 - 20
    }

    @Test
    void rut_thanh_cong_khi_du_so_du() {
        Account a = accountWithBalance(100);
        boolean ok = a.withdraw(Money.of(40), B, T);
        assertThat(ok).isTrue();
        assertThat(a.calculateBalance()).isEqualTo(Money.of(60));
    }

    @Test
    void rut_that_bai_khi_thieu_tien_VA_khong_lam_doi_so_du() {
        Account a = accountWithBalance(30);
        boolean ok = a.withdraw(Money.of(40), B, T);
        assertThat(ok).isFalse();
        // BẤT BIẾN: rút thất bại thì số dư không được thay đổi.
        assertThat(a.calculateBalance()).isEqualTo(Money.of(30));
    }

    @Test
    void rut_het_sach_so_du_van_hop_le() {
        Account a = accountWithBalance(40);
        assertThat(a.withdraw(Money.of(40), B, T)).isTrue();
        assertThat(a.calculateBalance()).isEqualTo(Money.ZERO);
    }

    @Test
    void nap_lam_tang_so_du() {
        Account a = accountWithBalance(10);
        a.deposit(Money.of(25), AccountId.EXTERNAL, T);
        assertThat(a.calculateBalance()).isEqualTo(Money.of(35));
    }
}
