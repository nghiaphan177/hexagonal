package com.acme.bank.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Money — Value Object bất biến, so sánh theo giá trị")
class MoneyTest {

    @Test
    void cong_tru_tra_ve_instance_moi() {
        assertThat(Money.of(10).plus(Money.of(5))).isEqualTo(Money.of(15));
        assertThat(Money.of(10).minus(Money.of(4))).isEqualTo(Money.of(6));
        assertThat(Money.of(7).negate()).isEqualTo(Money.of(-7));
    }

    @Test
    void kiem_tra_dau() {
        assertThat(Money.of(1).isPositive()).isTrue();
        assertThat(Money.ZERO.isPositive()).isFalse();
        assertThat(Money.ZERO.isPositiveOrZero()).isTrue();
        assertThat(Money.of(-1).isNegative()).isTrue();
    }

    @Test
    void so_sanh() {
        assertThat(Money.of(10).isGreaterThan(Money.of(5))).isTrue();
        assertThat(Money.of(10).isGreaterThanOrEqualTo(Money.of(10))).isTrue();
        assertThat(Money.of(4).isGreaterThan(Money.of(5))).isFalse();
    }

    @Test
    void bang_nhau_theo_gia_tri() {
        // Hai Money cùng giá trị thì BẰNG nhau — không phân biệt "cái nào".
        assertThat(Money.of(100)).isEqualTo(Money.of(100));
        assertThat(Money.of(100)).hasSameHashCodeAs(Money.of(100));
    }
}
