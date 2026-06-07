package com.acme.bank.bootstrap;

import com.acme.bank.adapter.out.persistence.inmemory.InMemoryAccountPersistenceAdapter;
import com.acme.bank.adapter.out.persistence.jdbc.JdbcAccountPersistenceAdapter;
import com.acme.bank.adapter.out.persistence.jdbc.JdbcSchema;
import com.acme.bank.adapter.out.persistence.jdbc.JdbcUrlDataSource;
import com.acme.bank.application.port.in.DepositUseCase;
import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.application.port.in.SendMoneyUseCase;
import com.acme.bank.application.port.out.AccountLock;
import com.acme.bank.application.port.out.DomainEventPublisher;
import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.application.service.DepositService;
import com.acme.bank.application.service.GetAccountBalanceService;
import com.acme.bank.application.service.MoneyTransferProperties;
import com.acme.bank.application.service.SendMoneyService;

import javax.sql.DataSource;
import java.time.Clock;

/**
 * RÁP HỆ THỐNG BẰNG TAY. Đọc {@link #create(Persistence)} từ trên xuống là thấy toàn bộ graph phụ thuộc:
 *
 * <pre>
 *   driven adapters (out)  →  use case services  →  (được driving adapter gọi vào)
 * </pre>
 *
 * <p>Đổi {@link Persistence} từ IN_MEMORY sang JDBC: chỉ thay đoạn chọn adapter lưu trữ, KHÔNG đụng
 * một dòng nào của use case hay domain. Đó là bằng chứng sống cho lời hứa của Ports &amp; Adapters.</p>
 */
public final class CompositionRoot {

    public enum Persistence { IN_MEMORY, JDBC }

    private final SendMoneyUseCase sendMoneyUseCase;
    private final DepositUseCase depositUseCase;
    private final GetAccountBalanceQuery getAccountBalanceQuery;

    private CompositionRoot(SendMoneyUseCase sendMoneyUseCase,
                            DepositUseCase depositUseCase,
                            GetAccountBalanceQuery getAccountBalanceQuery) {
        this.sendMoneyUseCase = sendMoneyUseCase;
        this.depositUseCase = depositUseCase;
        this.getAccountBalanceQuery = getAccountBalanceQuery;
    }

    public static CompositionRoot create(Persistence persistence) {
        // (1) Chọn DRIVEN ADAPTER lưu trữ — cài đặt cho LoadAccountPort + UpdateAccountStatePort.
        LoadAccountPort loadAccountPort;
        UpdateAccountStatePort updateAccountStatePort;

        switch (persistence) {
            case IN_MEMORY -> {
                InMemoryAccountPersistenceAdapter memory = new InMemoryAccountPersistenceAdapter();
                seedInMemory(memory);
                loadAccountPort = memory;
                updateAccountStatePort = memory;
            }
            case JDBC -> {
                // DB in-memory riêng cho mỗi tiến trình (tránh đụng dữ liệu giữa các lần chạy/test).
                DataSource dataSource = new JdbcUrlDataSource(
                        "jdbc:h2:mem:bank_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
                JdbcSchema.initialize(dataSource);
                seedJdbc(dataSource);
                JdbcAccountPersistenceAdapter jdbc = new JdbcAccountPersistenceAdapter(dataSource);
                loadAccountPort = jdbc;
                updateAccountStatePort = jdbc;
            }
            default -> throw new IllegalStateException("Persistence chưa hỗ trợ: " + persistence);
        }

        // (2) Các DRIVEN ADAPTER khác (khoá, phát sự kiện) + cấu hình + đồng hồ.
        AccountLock accountLock = new InMemoryAccountLock();
        DomainEventPublisher eventPublisher = new LoggingDomainEventPublisher();
        MoneyTransferProperties properties = MoneyTransferProperties.withDefaultThreshold();
        Clock clock = Clock.systemUTC();

        // (3) Dựng các USE CASE (input ports), TIÊM các port ở trên vào qua constructor.
        SendMoneyUseCase sendMoney = new SendMoneyService(
                loadAccountPort, updateAccountStatePort, accountLock, eventPublisher, properties, clock);
        DepositUseCase deposit = new DepositService(
                loadAccountPort, updateAccountStatePort, accountLock, clock);
        GetAccountBalanceQuery getBalance = new GetAccountBalanceService(loadAccountPort);

        return new CompositionRoot(sendMoney, deposit, getBalance);
    }

    private static void seedInMemory(InMemoryAccountPersistenceAdapter memory) {
        memory.seedAccount(1, 100);
        memory.seedAccount(2, 0);
    }

    private static void seedJdbc(DataSource dataSource) {
        JdbcSchema.seedAccount(dataSource, 1, 100);
        JdbcSchema.seedAccount(dataSource, 2, 0);
    }

    public SendMoneyUseCase sendMoneyUseCase() {
        return sendMoneyUseCase;
    }

    public DepositUseCase depositUseCase() {
        return depositUseCase;
    }

    public GetAccountBalanceQuery getAccountBalanceQuery() {
        return getAccountBalanceQuery;
    }
}
