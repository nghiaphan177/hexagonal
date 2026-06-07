package com.acme.bank.adapter.in.cli;

import com.acme.bank.application.port.in.DepositCommand;
import com.acme.bank.application.port.in.DepositUseCase;
import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.application.port.in.SendMoneyUseCase;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Money;
import com.acme.bank.domain.ThresholdExceededException;

import java.io.PrintStream;
import java.util.Objects;

/**
 * CLI adapter: mỗi lần gọi {@link #execute(String...)} xử lý đúng một lệnh.
 *
 * <pre>
 *   balance  &lt;accountId&gt;
 *   deposit  &lt;accountId&gt; &lt;amount&gt;
 *   transfer &lt;sourceId&gt; &lt;targetId&gt; &lt;amount&gt;
 * </pre>
 *
 * {@code out} được TIÊM vào (thay vì gọi thẳng {@code System.out}) ⇒ test bắt được đầu ra dễ dàng.
 */
public class BankCli {

    private final SendMoneyUseCase sendMoneyUseCase;
    private final DepositUseCase depositUseCase;
    private final GetAccountBalanceQuery getAccountBalanceQuery;
    private final PrintStream out;

    public BankCli(SendMoneyUseCase sendMoneyUseCase,
                   DepositUseCase depositUseCase,
                   GetAccountBalanceQuery getAccountBalanceQuery,
                   PrintStream out) {
        this.sendMoneyUseCase = Objects.requireNonNull(sendMoneyUseCase);
        this.depositUseCase = Objects.requireNonNull(depositUseCase);
        this.getAccountBalanceQuery = Objects.requireNonNull(getAccountBalanceQuery);
        this.out = Objects.requireNonNull(out);
    }

    public void execute(String... args) {
        if (args == null || args.length == 0) {
            printUsage();
            return;
        }
        try {
            switch (args[0]) {
                case "balance" -> {
                    AccountId id = AccountId.of(Long.parseLong(args[1]));
                    Money balance = getAccountBalanceQuery.getAccountBalance(id);
                    out.println("Số dư tài khoản " + id.value() + " = " + balance.amount());
                }
                case "deposit" -> {
                    AccountId id = AccountId.of(Long.parseLong(args[1]));
                    long amount = Long.parseLong(args[2]);
                    depositUseCase.deposit(new DepositCommand(id, Money.of(amount)));
                    Money balance = getAccountBalanceQuery.getAccountBalance(id);
                    out.println("Đã nạp " + amount + " vào tài khoản " + id.value()
                            + ". Số dư mới = " + balance.amount());
                }
                case "transfer" -> {
                    AccountId source = AccountId.of(Long.parseLong(args[1]));
                    AccountId target = AccountId.of(Long.parseLong(args[2]));
                    long amount = Long.parseLong(args[3]);
                    boolean ok = sendMoneyUseCase.sendMoney(new SendMoneyCommand(source, target, Money.of(amount)));
                    if (ok) {
                        out.println("Chuyển " + amount + " từ TK " + source.value()
                                + " -> TK " + target.value() + ": THÀNH CÔNG");
                    } else {
                        out.println("Chuyển THẤT BẠI: tài khoản nguồn không đủ số dư");
                    }
                }
                default -> printUsage();
            }
        } catch (AccountNotFoundException e) {
            out.println("Lỗi: " + e.getMessage());
        } catch (ThresholdExceededException e) {
            out.println("Vi phạm chính sách: " + e.getMessage());
        } catch (NumberFormatException e) {
            out.println("Tham số phải là số: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            out.println("Tham số không hợp lệ: " + e.getMessage());
        } catch (ArrayIndexOutOfBoundsException e) {
            out.println("Thiếu tham số cho lệnh '" + args[0] + "'.");
            printUsage();
        }
    }

    private void printUsage() {
        out.println("""
                Cách dùng:
                  balance  <accountId>
                  deposit  <accountId> <amount>
                  transfer <sourceId> <targetId> <amount>""");
    }
}
