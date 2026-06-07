package com.acme.bank.adapter.in.cli;

import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.domain.Money;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ngay cả ADAPTER cũng dễ test, vì nó cũng chỉ phụ thuộc các input port (interface).
 * Ở đây ta fake use case bằng LAMBDA — không Spring, không mạng, không DB.
 */
class BankCliTest {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

    private String output() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void lenh_balance_in_so_du() {
        GetAccountBalanceQuery query = id -> Money.of(123); // SAM interface ⇒ lambda
        BankCli cli = new BankCli(cmd -> true, cmd -> { }, query, out);

        cli.execute("balance", "7");

        assertThat(output()).contains("7").contains("123");
    }

    @Test
    void lenh_transfer_thanh_cong() {
        BankCli cli = new BankCli(cmd -> true, cmd -> { }, id -> Money.ZERO, out);
        cli.execute("transfer", "1", "2", "40");
        assertThat(output()).contains("THÀNH CÔNG");
    }

    @Test
    void lenh_transfer_that_bai_khi_use_case_tra_ve_false() {
        BankCli cli = new BankCli(cmd -> false, cmd -> { }, id -> Money.ZERO, out);
        cli.execute("transfer", "1", "2", "40");
        assertThat(output()).contains("THẤT BẠI");
    }

    @Test
    void khong_co_lenh_thi_in_huong_dan() {
        BankCli cli = new BankCli(cmd -> true, cmd -> { }, id -> Money.ZERO, out);
        cli.execute();
        assertThat(output()).contains("Cách dùng");
    }
}
