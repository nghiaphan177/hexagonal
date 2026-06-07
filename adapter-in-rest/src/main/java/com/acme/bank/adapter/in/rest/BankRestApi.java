package com.acme.bank.adapter.in.rest;

import com.acme.bank.application.port.in.DepositCommand;
import com.acme.bank.application.port.in.DepositUseCase;
import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.application.port.in.SendMoneyCommand;
import com.acme.bank.application.port.in.SendMoneyUseCase;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Money;
import com.acme.bank.domain.ThresholdExceededException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * REST adapter tối giản, không phụ thuộc thư viện ngoài.
 *
 * <p>Các tuyến (dùng query param cho gọn — phần (de)serialize body JSON là việc của adapter,
 * không phải của lõi; trong dự án thật bạn sẽ dùng Jackson/Spring tại đúng lớp này):</p>
 * <pre>
 *   GET  /accounts/{id}/balance
 *   POST /accounts/{id}/deposit?amount=N
 *   POST /transfers?source=A&amp;target=B&amp;amount=N
 * </pre>
 */
public class BankRestApi {

    private final SendMoneyUseCase sendMoneyUseCase;
    private final DepositUseCase depositUseCase;
    private final GetAccountBalanceQuery getAccountBalanceQuery;
    private HttpServer server;

    public BankRestApi(SendMoneyUseCase sendMoneyUseCase,
                       DepositUseCase depositUseCase,
                       GetAccountBalanceQuery getAccountBalanceQuery) {
        this.sendMoneyUseCase = Objects.requireNonNull(sendMoneyUseCase);
        this.depositUseCase = Objects.requireNonNull(depositUseCase);
        this.getAccountBalanceQuery = Objects.requireNonNull(getAccountBalanceQuery);
    }

    /** Khởi động server; truyền 0 để hệ điều hành cấp cổng trống. Trả về cổng thực tế. */
    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/accounts", this::handleAccounts);
        server.createContext("/transfers", this::handleTransfers);
        server.setExecutor(null);
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleAccounts(HttpExchange exchange) throws IOException {
        try {
            String[] parts = exchange.getRequestURI().getPath().split("/"); // ["","accounts","{id}","action"]
            if (parts.length < 4) {
                send(exchange, 404, error("Tuyến không hợp lệ. Dạng đúng: /accounts/{id}/balance | /deposit"));
                return;
            }
            AccountId accountId = AccountId.of(Long.parseLong(parts[2]));
            String action = parts[3];
            Map<String, String> query = queryParams(exchange.getRequestURI().getRawQuery());

            switch (action) {
                case "balance" -> {
                    if (!"GET".equals(exchange.getRequestMethod())) {
                        send(exchange, 405, error("Dùng phương thức GET"));
                        return;
                    }
                    Money balance = getAccountBalanceQuery.getAccountBalance(accountId);
                    send(exchange, 200, "{\"accountId\":" + accountId.value()
                            + ",\"balance\":" + balance.amount() + "}");
                }
                case "deposit" -> {
                    if (!"POST".equals(exchange.getRequestMethod())) {
                        send(exchange, 405, error("Dùng phương thức POST"));
                        return;
                    }
                    long amount = Long.parseLong(query.getOrDefault("amount", "0"));
                    depositUseCase.deposit(new DepositCommand(accountId, Money.of(amount)));
                    Money balance = getAccountBalanceQuery.getAccountBalance(accountId);
                    send(exchange, 200, "{\"status\":\"ok\",\"balance\":" + balance.amount() + "}");
                }
                default -> send(exchange, 404, error("Action không hỗ trợ: " + action));
            }
        } catch (AccountNotFoundException e) {
            send(exchange, 404, error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            send(exchange, 400, error(e.getMessage()));
        } catch (RuntimeException e) {
            send(exchange, 500, error("Lỗi máy chủ: " + e.getMessage()));
        }
    }

    private void handleTransfers(HttpExchange exchange) throws IOException {
        try {
            if (!"POST".equals(exchange.getRequestMethod())) {
                send(exchange, 405, error("Dùng phương thức POST"));
                return;
            }
            Map<String, String> query = queryParams(exchange.getRequestURI().getRawQuery());
            AccountId source = AccountId.of(Long.parseLong(query.get("source")));
            AccountId target = AccountId.of(Long.parseLong(query.get("target")));
            long amount = Long.parseLong(query.get("amount"));

            boolean ok = sendMoneyUseCase.sendMoney(new SendMoneyCommand(source, target, Money.of(amount)));
            if (ok) {
                send(exchange, 200, "{\"status\":\"ok\"}");
            } else {
                send(exchange, 409, error("Chuyển thất bại: không đủ số dư"));
            }
        } catch (ThresholdExceededException e) {
            send(exchange, 422, error(e.getMessage()));
        } catch (AccountNotFoundException e) {
            send(exchange, 404, error(e.getMessage()));
        } catch (IllegalArgumentException | NullPointerException e) {
            send(exchange, 400, error("Tham số không hợp lệ: cần source, target, amount"));
        } catch (RuntimeException e) {
            send(exchange, 500, error("Lỗi máy chủ: " + e.getMessage()));
        }
    }

    // ---------- tiện ích HTTP thuần (đặc thù adapter, không liên quan nghiệp vụ) ----------

    private static Map<String, String> queryParams(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return map;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String error(String message) {
        String safe = message == null ? "" : message.replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"error\":\"" + safe + "\"}";
    }
}
