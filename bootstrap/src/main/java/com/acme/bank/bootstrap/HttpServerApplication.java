package com.acme.bank.bootstrap;

import com.acme.bank.adapter.in.rest.BankRestApi;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;

/**
 * {@code main()} #2 — chạy DRIVING adapter REST trên CÙNG lõi.
 *
 * <p>Chọn kho lưu trữ qua system property: {@code -Dbank.persistence=jdbc} (mặc định in_memory).
 * Đây là minh hoạ rõ nhất: đổi adapter đầu vào (CLI → REST) và adapter đầu ra (in-memory → JDBC)
 * mà KHÔNG đụng tới domain/application.</p>
 */
public final class HttpServerApplication {

    private static final int PORT = 8080;

    private HttpServerApplication() { }

    public static void main(String[] args) throws IOException {
        CompositionRoot.Persistence persistence = parsePersistence();
        CompositionRoot root = CompositionRoot.create(persistence);

        BankRestApi api = new BankRestApi(
                root.sendMoneyUseCase(), root.depositUseCase(), root.getAccountBalanceQuery());
        int port = api.start(PORT);

        System.out.println("Hexagonal Bank REST API: http://localhost:" + port
                + "   (luu tru = " + persistence + ")");
        System.out.println("Thu cac lenh sau:");
        System.out.println("  curl http://localhost:" + port + "/accounts/1/balance");
        System.out.println("  curl -X POST \"http://localhost:" + port + "/accounts/1/deposit?amount=50\"");
        System.out.println("  curl -X POST \"http://localhost:" + port + "/transfers?source=1&target=2&amount=40\"");
        System.out.println("Nhan Ctrl+C de dung.");

        Runtime.getRuntime().addShutdownHook(new Thread(api::stop));

        // Giữ tiến trình sống để server phục vụ request.
        try {
            new CountDownLatch(1).await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static CompositionRoot.Persistence parsePersistence() {
        String value = System.getProperty("bank.persistence", "in_memory");
        return "jdbc".equalsIgnoreCase(value)
                ? CompositionRoot.Persistence.JDBC
                : CompositionRoot.Persistence.IN_MEMORY;
    }
}
