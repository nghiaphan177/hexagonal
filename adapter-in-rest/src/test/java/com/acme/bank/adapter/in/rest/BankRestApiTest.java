package com.acme.bank.adapter.in.rest;

import com.acme.bank.application.port.in.GetAccountBalanceQuery;
import com.acme.bank.domain.Money;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test tích hợp cho driving adapter: khởi động server thật trên cổng ngẫu nhiên (0),
 * gọi vào bằng HttpClient của JDK, kiểm tra mã trạng thái + body. Use case được fake bằng lambda.
 */
class BankRestApiTest {

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(int port, String path) throws Exception {
        return http.send(HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(int port, String path) throws Exception {
        return http.send(HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:" + port + path))
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void doc_so_du_va_chuyen_tien_thanh_cong() throws Exception {
        GetAccountBalanceQuery query = id -> Money.of(id.value() == 1 ? 60 : 40);
        BankRestApi api = new BankRestApi(cmd -> true, cmd -> { }, query);
        int port = api.start(0);
        try {
            HttpResponse<String> balance = get(port, "/accounts/1/balance");
            assertThat(balance.statusCode()).isEqualTo(200);
            assertThat(balance.body()).contains("\"balance\":60");

            HttpResponse<String> transfer = post(port, "/transfers?source=1&target=2&amount=40");
            assertThat(transfer.statusCode()).isEqualTo(200);
            assertThat(transfer.body()).contains("ok");
        } finally {
            api.stop();
        }
    }

    @Test
    void khong_du_tien_tra_ve_409() throws Exception {
        BankRestApi api = new BankRestApi(cmd -> false, cmd -> { }, id -> Money.ZERO);
        int port = api.start(0);
        try {
            HttpResponse<String> transfer = post(port, "/transfers?source=1&target=2&amount=40");
            assertThat(transfer.statusCode()).isEqualTo(409);
        } finally {
            api.stop();
        }
    }

    @Test
    void tham_so_thieu_tra_ve_400() throws Exception {
        BankRestApi api = new BankRestApi(cmd -> true, cmd -> { }, id -> Money.ZERO);
        int port = api.start(0);
        try {
            HttpResponse<String> transfer = post(port, "/transfers?source=1"); // thiếu target & amount
            assertThat(transfer.statusCode()).isEqualTo(400);
        } finally {
            api.stop();
        }
    }
}
