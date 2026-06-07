package com.acme.bank.application.port.in;

import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("SendMoneyCommand — self-validating command (kiểm tra hợp lệ tại biên)")
class SendMoneyCommandTest {

    @Test
    void hop_le_thi_tao_duoc() {
        assertThatCode(() -> new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(10)))
                .doesNotThrowAnyException();
    }

    @Test
    void tu_choi_so_tien_khong_duong() {
        assertThatThrownBy(() -> new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(-5)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tu_choi_chuyen_cho_chinh_minh() {
        assertThatThrownBy(() -> new SendMoneyCommand(AccountId.of(1), AccountId.of(1), Money.of(10)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
