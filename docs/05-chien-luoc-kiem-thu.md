# 05 — Chiến lược kiểm thử: phần thưởng lớn nhất của Hexagonal

Giá trị "tiền tươi" dễ thấy nhất của Ports & Adapters là **khả năng kiểm thử**. Vì mọi ranh giới đều là
interface, bạn cắm test vào bất kỳ đâu mà không cần dựng cả hệ thống.

## Tháp test ánh xạ vào kiến trúc

```
        ▲ ít, chậm, đắt
        │   ┌───────────────────────────────────────────────┐
        │   │  Architecture tests (ArchUnit)                 │  ← giữ kiến trúc đúng
        │   ├───────────────────────────────────────────────┤
        │   │  End-to-end (CompositionRoot, cả 2 lưu trữ)    │  ← ráp thật, ít thôi
        │   ├───────────────────────────────────────────────┤
        │   │  Adapter integration (REST/HttpClient, JDBC/H2)│  ← mỗi adapter vài test
        │   ├───────────────────────────────────────────────┤
        │   │  Use-case tests (fake / Mockito)               │  ← NHIỀU: phần lớn logic ở đây
        │   ├───────────────────────────────────────────────┤
        │   │  Domain unit tests (thuần, không mock)         │  ← RẤT NHIỀU, mili-giây
        │   └───────────────────────────────────────────────┘
        ▼ nhiều, nhanh, rẻ
```

## Tầng 1 — Domain: test thuần, không mock, không framework

[`AccountTest`](../domain/src/test/java/com/acme/bank/domain/AccountTest.java),
[`MoneyTest`](../domain/src/test/java/com/acme/bank/domain/MoneyTest.java).
Chỉ `new Account(...)` rồi assert. Không Spring, không DB, không mock. Chạy ~mili-giây.

```java
Account a = Account.withId(A, Money.of(30), new ActivityWindow());
assertThat(a.withdraw(Money.of(40), B, T)).isFalse();      // không đủ tiền
assertThat(a.calculateBalance()).isEqualTo(Money.of(30));  // BẤT BIẾN: không đổi
```
Đây là nơi đặt **nhiều test nhất**, vì đây là nơi quy tắc nghiệp vụ sống. Test rẻ ⇒ viết nhiều ⇒ tự tin cao.

## Tầng 2 — Use case: hai phong cách test (đều nhờ output port là interface)

### (a) Fake tự viết — xem [`SendMoneyServiceTest`](../application/src/test/java/com/acme/bank/application/service/SendMoneyServiceTest.java)
Tự viết cài đặt giả của output port. Hợp khi cần "hành vi giả có trạng thái" (vd kho RAM nhỏ) và muốn
test đọc như một câu chuyện.
```java
static class InMemoryAccounts implements LoadAccountPort, UpdateAccountStatePort { ... }
```

### (b) Mockito — xem [`SendMoneyServiceMockitoTest`](../application/src/test/java/com/acme/bank/application/service/SendMoneyServiceMockitoTest.java)
Chuẩn doanh nghiệp, ngắn gọn khi chỉ cần "stub trả về X" + "verify đã gọi Y".
```java
when(loadAccountPort.loadAccount(AccountId.of(1))).thenReturn(source);
verify(updateAccountStatePort).updateActivities(source);
verify(eventPublisher).publish(any(MoneyTransferredEvent.class));
```

> **Khoảnh khắc giác ngộ**: trong [`BankCliTest`](../adapter-in-cli/src/test/java/com/acme/bank/adapter/in/cli/BankCliTest.java),
> fake còn được viết bằng **lambda** vì input port là interface một-phương-thức:
> `GetAccountBalanceQuery query = id -> Money.of(123);`. Kiến trúc tốt khiến test gần như "miễn phí".

### Phân loại test double (dùng đúng từ)
| Loại | Là gì | Khi nào |
|---|---|---|
| **Stub** | trả về giá trị định sẵn | cung cấp đầu vào cho SUT |
| **Mock** | ghi nhận & kiểm chứng tương tác | xác minh "đã gọi đúng cái cần gọi" |
| **Fake** | cài đặt thật-nhưng-nhẹ (vd Map) | cần hành vi có trạng thái |
| **Spy** | bọc đối tượng thật, ghi nhận | hiếm dùng, khi cần phần thật |

## Tầng 3 — Adapter: integration test có mục tiêu

### Driving adapter (REST): khởi động server thật, gọi HttpClient
[`BankRestApiTest`](../adapter-in-rest/src/test/java/com/acme/bank/adapter/in/rest/BankRestApiTest.java)
mở server trên cổng `0` (ngẫu nhiên), fake use case bằng lambda, kiểm tra **mã trạng thái + body**:
```java
BankRestApi api = new BankRestApi(cmd -> false, cmd -> {}, id -> Money.ZERO); // luôn "không đủ tiền"
... assertThat(transfer.statusCode()).isEqualTo(409);   // chỉ test phần DỊCH của adapter
```
Lưu ý: **không** test lại quy tắc nghiệp vụ ở đây (đã test ở tầng dưới). Chỉ test phần *adapter chịu trách
nhiệm*: route, parse, ánh xạ exception → status.

### Driven adapter (JDBC): chạy DB thật (H2 in-memory)
[`JdbcAccountPersistenceAdapterTest`](../adapter-out-persistence-jdbc/src/test/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapterTest.java)
tạo H2 thật, ghi rồi nạp lại, kiểm tra mapping bảng↔domain đúng. Mỗi test một DB riêng để cách ly.

## Tầng 4 — End-to-end: ráp thật, ít thôi

[`EndToEndIntegrationTest`](../bootstrap/src/test/java/com/acme/bank/bootstrap/EndToEndIntegrationTest.java)
dùng `CompositionRoot` thật và chạy **cùng kịch bản trên CẢ in-memory lẫn JDBC** qua `@EnumSource`:
```java
@ParameterizedTest @EnumSource(CompositionRoot.Persistence.class)
void chuyen_tien_dau_cuoi(CompositionRoot.Persistence persistence) { ... }
```
Đây là "định lý trung tâm" được kiểm chứng: tráo adapter ⇒ hành vi nghiệp vụ không đổi.

## Tầng 5 — Architecture tests: giữ cho kiến trúc không mục ruỗng

[`HexagonalArchitectureTest`](../architecture-tests/src/test/java/com/acme/bank/archtest/HexagonalArchitectureTest.java).
Đây là test về *cấu trúc* chứ không về *hành vi* — nhưng cực kỳ giá trị ở quy mô đội lớn (xem [02](02-quy-tac-phu-thuoc.md)).

## Quy tắc vàng về test ở từng tầng

1. **Logic nghiệp vụ ⇒ test ở domain/use case** (nhanh, nhiều). ĐỪNG test quy tắc số dư qua REST.
2. **Adapter ⇒ chỉ test phần dịch** (route/parse/mapping/exception), không test lại nghiệp vụ.
3. **E2E ⇒ vài đường "hạnh phúc" + 1-2 lỗi tiêu biểu**, không nhân bản mọi nhánh.
4. **Đừng mock cái mình không sở hữu** một cách bừa bãi; mock *port của mình*, không mock `Connection`.
5. **Thời gian/ngẫu nhiên là đầu vào** (`Clock`), không phải hiệu ứng lề — để test tất định.

## Vì sao điều này quan trọng ở cấp doanh nghiệp?

- 80% test là **đơn vị nhanh** ⇒ CI chạy phút thay vì giờ ⇒ vòng phản hồi ngắn ⇒ năng suất cao.
- Đổi DB/đổi giao thức ⇒ chỉ viết lại **integration test của adapter đó**, bộ test nghiệp vụ giữ nguyên.
- Test không phụ thuộc hạ tầng ⇒ ít "flaky test" (chập chờn vì mạng/DB) ⇒ niềm tin vào CI cao.

➡️ Tiếp theo: [04 — So sánh các kiến trúc](04-so-sanh-kien-truc.md)
