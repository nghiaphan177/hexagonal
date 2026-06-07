package com.acme.bank.bootstrap;

import com.acme.bank.adapter.in.cli.BankCli;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * {@code main()} #1 — chạy DRIVING adapter CLI trên lõi đã ráp ở {@link CompositionRoot}.
 *
 * <p>Không tham số: chạy một kịch bản demo. Có tham số: thực thi đúng một lệnh
 * (vd: {@code java ... PlainCliApplication transfer 1 2 40}).</p>
 */
public final class PlainCliApplication {

    private PlainCliApplication() { }

    public static void main(String[] args) {
        // Ép UTF-8 để tiếng Việt hiển thị đúng (trên Windows có thể cần thêm: chcp 65001).
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

        CompositionRoot root = CompositionRoot.create(CompositionRoot.Persistence.IN_MEMORY);
        BankCli cli = new BankCli(
                root.sendMoneyUseCase(), root.depositUseCase(), root.getAccountBalanceQuery(), out);

        if (args.length > 0) {
            cli.execute(args);
            return;
        }

        out.println("==================================================================");
        out.println(" DEMO Hexagonal Bank  |  lưu trữ: IN-MEMORY  |  wiring: thủ công");
        out.println("==================================================================");

        out.println("\n-- Số dư ban đầu --");
        cli.execute("balance", "1");
        cli.execute("balance", "2");

        out.println("\n-- Chuyển 40 từ TK1 -> TK2 (sẽ phát 1 domain event) --");
        cli.execute("transfer", "1", "2", "40");
        cli.execute("balance", "1");
        cli.execute("balance", "2");

        out.println("\n-- Nạp 100 vào TK1 --");
        cli.execute("deposit", "1", "100");

        out.println("\n-- Chuyển vượt ngưỡng 1.000.000 (chính sách chặn) --");
        cli.execute("transfer", "1", "2", "5000000");

        out.println("\n-- Chuyển quá số dư của TK2 (thất bại nghiệp vụ) --");
        cli.execute("transfer", "2", "1", "999999");

        out.println("\nXong. Mở README.md để hiểu vai trò từng lớp.");
    }
}
