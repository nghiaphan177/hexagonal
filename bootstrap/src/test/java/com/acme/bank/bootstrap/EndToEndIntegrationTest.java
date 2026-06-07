package com.acme.bank.bootstrap;

import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.Money;
import com.acme.bank.domain.ThresholdExceededException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test ĐẦU-CUỐI hệ thống đã ráp đầy đủ. Chạy CÙNG kịch bản với CẢ HAI loại lưu trữ
 * (IN_MEMORY và JDBC) qua {@code @EnumSource} ⇒ chứng minh lõi nghiệp vụ KHÔNG đổi hành vi
 * dù tráo adapter hạ tầng. Đây là "định lý" trung tâm của Hexagonal Architecture.
 */
class EndToEndIntegrationTest {

    @ParameterizedTest
    @EnumSource(CompositionRoot.Persistence.class)
    void chuyen_tien_dau_cuoi(CompositionRoot.Persistence persistence) {
        CompositionRoot root = CompositionRoot.create(persistence);

        assertThat(root.getAccountBalanceQuery().getAccountBalance(AccountId.of(1))).isEqualTo(Money.of(100));
        assertThat(root.getAccountBalanceQuery().getAccountBalance(AccountId.of(2))).isEqualTo(Money.ZERO);

        boolean ok = root.sendMoneyUseCase()
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(40)));

        assertThat(ok).isTrue();
        assertThat(root.getAccountBalanceQuery().getAccountBalance(AccountId.of(1))).isEqualTo(Money.of(60));
        assertThat(root.getAccountBalanceQuery().getAccountBalance(AccountId.of(2))).isEqualTo(Money.of(40));
    }

    @ParameterizedTest
    @EnumSource(CompositionRoot.Persistence.class)
    void vuot_nguong_bi_chan_o_moi_loai_luu_tru(CompositionRoot.Persistence persistence) {
        CompositionRoot root = CompositionRoot.create(persistence);
        assertThatThrownBy(() -> root.sendMoneyUseCase()
                .sendMoney(new SendMoneyCommand(AccountId.of(1), AccountId.of(2), Money.of(5_000_000))))
                .isInstanceOf(ThresholdExceededException.class);
    }
}
