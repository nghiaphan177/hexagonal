# Hexagonal Architecture — Dự án học toàn diện (Java)

> Mục tiêu: hiểu **bản chất** kiến trúc Hexagonal (Ports & Adapters), không chỉ "biết vẽ lục giác",
> mà đủ sâu để **ra quyết định kiến trúc ở cấp doanh nghiệp/tập đoàn**: khi nào dùng, khi nào không,
> đánh đổi gì, mở rộng ra sao, tổ chức đội ngũ thế nào.

Dự án mô phỏng một **lõi ngân hàng** (mở/đọc số dư, nạp tiền, chuyển khoản) bằng **Java thuần**
(không Spring ở lõi), tổ chức thành **multi-module Maven**. Mỗi module là một "vòng" của lục giác,
và **quy tắc phụ thuộc được ÉP bằng chính cấu trúc module** — đây là điều khiến dự án này khác với
các demo "hexagonal" chỉ chia package.

---

## 1. Bản đồ lục giác ↔ module

```
        PHÍA DRIVING (primary)                  LÕI (không phụ thuộc ai)                PHÍA DRIVEN (secondary)
        "có người lái ứng dụng"                                                        "ứng dụng lái người khác"

   ┌────────────────────┐                ╔══════════════════════════════════╗
   │  adapter-in-rest    │── HTTP ──▶     ║          INPUT PORTS             ║
   │  (JDK HttpServer)   │   gọi vào      ║  SendMoneyUseCase                ║
   └────────────────────┘                ║  DepositUseCase                  ║
                                          ║  GetAccountBalanceQuery          ║
   ┌────────────────────┐                ╠══════════════════════════════════╣        ┌─────────────────────────────┐
   │  adapter-in-cli     │── argv ──▶     ║      application (services)      ║        │ adapter-out-persistence-jdbc │
   │  (console)          │   gọi vào      ║   SendMoneyService ...           ║        │  (JDBC + H2)                 │
   └────────────────────┘                ║  ┌────────────────────────────┐  ║        └─────────────────────────────┘
                                          ║  │        domain (lõi)        │  ║   cài đặt        ▲ implements
                                          ║  │ Account · Money · Activity │  ║◀── OUTPUT ──┐    │
                                          ║  │ bất biến · domain events   │  ║    PORTS     │   ┌─────────────────────────────┐
                                          ║  └────────────────────────────┘  ║  LoadAccountPort │ adapter-out-persistence-     │
                                          ╚══════════════════════════════════╝  UpdateAccount... │  inmemory (Map RAM)          │
                                                                                 AccountLock      └─────────────────────────────┘
                                                                                 DomainEventPublisher
                       bootstrap = Composition Root: ráp TẤT CẢ lại (wiring thủ công) + main()
```

**Quy tắc vàng (đọc kỹ):** mọi mũi tên phụ thuộc đều trỏ **TỪ NGOÀI VÀO TRONG**. Adapter biết về
application; application biết về domain; **domain không biết gì cả**. Phía driven "đảo chiều":
application *định nghĩa* output port (interface), adapter hạ tầng *cài đặt* nó → phụ thuộc lại trỏ
vào trong (Dependency Inversion).

| Module | Vai trò trong lục giác | Phụ thuộc | Có framework? |
|---|---|---|---|
| [`domain`](domain) | Lõi nghiệp vụ (Aggregate, Value Object, Domain Event) | **không gì cả** | ❌ thuần JDK |
| [`application`](application) | Use case + Ports (in/out) | chỉ `domain` | ❌ thuần JDK |
| [`adapter-in-rest`](adapter-in-rest) | Driving adapter: REST | `application` | ✅ `com.sun.net.httpserver` (có sẵn JDK) |
| [`adapter-in-cli`](adapter-in-cli) | Driving adapter: CLI | `application` | ❌ |
| [`adapter-out-persistence-inmemory`](adapter-out-persistence-inmemory) | Driven adapter: lưu RAM | `application` | ❌ |
| [`adapter-out-persistence-jdbc`](adapter-out-persistence-jdbc) | Driven adapter: DB | `application` | ✅ H2 (chỉ runtime) |
| [`bootstrap`](bootstrap) | Composition Root + `main()` | tất cả | (ráp tay) |
| [`architecture-tests`](architecture-tests) | ArchUnit ép quy tắc kiến trúc | tất cả (test) | ✅ ArchUnit |

> Vì `domain`/`application` **không có** framework trên classpath (xem các `pom.xml`), bạn **không thể**
> lỡ tay import Spring/JDBC vào lõi — và nếu cố, [ArchUnit](architecture-tests/src/test/java/com/acme/bank/archtest/HexagonalArchitectureTest.java) sẽ báo đỏ.

---

## 2. Chạy thử trong 60 giây

Yêu cầu: **chỉ cần JDK 21+** (dự án target Java 21; máy có JDK mới hơn vẫn chạy). Không cần cài Maven —
đã có **Maven Wrapper**.

```powershell
# Windows (PowerShell)
.\mvnw.cmd clean install          # build + chạy 44 test (gồm cả ArchUnit)
```
```bash
# macOS / Linux
./mvnw clean install
```

### Chạy demo CLI (driving adapter = CLI, lưu trữ = in-memory)
```powershell
java -cp "bootstrap/target/hexagonal-bank.jar" com.acme.bank.bootstrap.PlainCliApplication
```
Hoặc một lệnh đơn lẻ:
```powershell
java -cp "bootstrap/target/hexagonal-bank.jar" com.acme.bank.bootstrap.PlainCliApplication transfer 1 2 40
```

### Chạy REST API (driving adapter = REST). Đổi lưu trữ bằng `-Dbank.persistence=jdbc`
```powershell
java -jar bootstrap/target/hexagonal-bank.jar
#  hoặc dùng DB H2:
java "-Dbank.persistence=jdbc" -jar bootstrap/target/hexagonal-bank.jar
```
```bash
curl http://localhost:8080/accounts/1/balance
curl -X POST "http://localhost:8080/accounts/1/deposit?amount=50"
curl -X POST "http://localhost:8080/transfers?source=1&target=2&amount=40"
```

> **Tiếng Việt bị vỡ trên Windows console?** Chạy `chcp 65001` trước, hoặc thêm `-Dstdout.encoding=UTF-8`.

**Điểm mấu chốt để chiêm nghiệm:** cùng một lõi (`domain` + `application`) được chạy bởi **CLI hay REST**
(đổi driving adapter) và lưu bằng **RAM hay H2** (đổi driven adapter) — mà **không sửa một dòng nghiệp vụ nào**.
Bằng chứng "code hoá" nằm ở [`EndToEndIntegrationTest`](bootstrap/src/test/java/com/acme/bank/bootstrap/EndToEndIntegrationTest.java):
cùng kịch bản chạy qua cả 2 loại lưu trữ.

---

## 3. Lộ trình học (đọc theo thứ tự)

Từ nền tảng → đến quyết định cấp tập đoàn:

1. [`docs/01-khai-niem-cot-loi.md`](docs/01-khai-niem-cot-loi.md) — Vì sao có hexagonal? 3 ý tưởng cốt lõi.
2. [`docs/02-quy-tac-phu-thuoc.md`](docs/02-quy-tac-phu-thuoc.md) — Dependency Rule & Dependency Inversion (trái tim).
3. [`docs/03-ports-va-adapters.md`](docs/03-ports-va-adapters.md) — Phân loại đầy đủ: driving/driven, input/output port.
4. [`docs/05-chien-luoc-kiem-thu.md`](docs/05-chien-luoc-kiem-thu.md) — Vì sao kiến trúc này test cực sướng.
5. [`docs/04-so-sanh-kien-truc.md`](docs/04-so-sanh-kien-truc.md) — Hexagonal vs Layered vs Onion vs Clean.
6. [`docs/07-anti-patterns.md`](docs/07-anti-patterns.md) — 12 lỗi thường gặp giết chết kiến trúc.
7. [`docs/08-ddd-va-hexagonal.md`](docs/08-ddd-va-hexagonal.md) — Quan hệ với Domain-Driven Design.
8. [`docs/06-khi-nao-dung-va-khong.md`](docs/06-khi-nao-dung-va-khong.md) — **Khung ra quyết định** (dùng/không dùng).
9. [`docs/09-enterprise-playbook.md`](docs/09-enterprise-playbook.md) — **Cấp tập đoàn**: microservices, đội ngũ, di trú, Spring.
10. [`docs/adr/`](docs/adr) — Các **Architecture Decision Record** mẫu của chính dự án này.
11. [`docs/10-bai-tap-thuc-hanh.md`](docs/10-bai-tap-thuc-hanh.md) — **10 bài tập lũy tiến** (LÀM mới thành chuyên gia).

---

## 4. Các "khoảnh khắc giác ngộ" nên tự kiểm chứng trong code

| Bài học | Nhìn vào đâu |
|---|---|
| Lõi không có setter, tự gác bất biến | [`Account.java`](domain/src/main/java/com/acme/bank/domain/Account.java) |
| Output port = Dependency Inversion | [`port/out`](application/src/main/java/com/acme/bank/application/port/out) |
| Use case điều phối, không chứa hạ tầng | [`SendMoneyService.java`](application/src/main/java/com/acme/bank/application/service/SendMoneyService.java) |
| Test use case bằng fake/lambda, không cần Spring | [`SendMoneyServiceTest.java`](application/src/test/java/com/acme/bank/application/service/SendMoneyServiceTest.java) |
| Adapter dịch exception → mã giao thức | [`BankRestApi.java`](adapter-in-rest/src/main/java/com/acme/bank/adapter/in/rest/BankRestApi.java) |
| Tráo adapter lưu trữ không đụng lõi | [`CompositionRoot.java`](bootstrap/src/main/java/com/acme/bank/bootstrap/CompositionRoot.java) |
| Wiring tay = bản chất của DI/Spring | [`CompositionRoot.java`](bootstrap/src/main/java/com/acme/bank/bootstrap/CompositionRoot.java) |
| Ép kiến trúc tự động (fitness functions) | [`HexagonalArchitectureTest.java`](architecture-tests/src/test/java/com/acme/bank/archtest/HexagonalArchitectureTest.java) |

---

## 5. Bộ test (44 test) chứng minh điều gì?

| Tầng test | Module | Chứng minh |
|---|---|---|
| Đơn vị domain | `domain` | Bất biến nghiệp vụ đúng, test mili-giây, không phụ thuộc |
| Use case (fake) | `application` | Logic điều phối đúng mà không cần framework |
| Use case (Mockito) | `application` | Phong cách doanh nghiệp: mock output port |
| Tích hợp adapter | `adapter-*` | REST trả đúng status, JDBC ghi/đọc đúng DB thật |
| Đầu-cuối | `bootstrap` | Cùng nghiệp vụ chạy đúng trên CẢ in-memory lẫn JDBC |
| Kiến trúc | `architecture-tests` | Quy tắc phụ thuộc không bị vi phạm |

---

## 6. Vì sao chọn các công nghệ này? (đây cũng là tư duy ra quyết định)

- **Java 21 (LTS)** dù máy có thể có JDK mới hơn → ưu tiên ổn định doanh nghiệp hơn "mới nhất".
- **Lõi thuần Java, không Spring** → để bạn thấy hexagonal là *nguyên tắc*, không phải *thư viện*. Spring chỉ là
  một cách *tự động hoá* việc ráp adapter. Xem ánh xạ sang Spring ở [docs 09](docs/09-enterprise-playbook.md).
- **REST bằng `HttpServer` của JDK** → chứng minh "REST ≠ Spring".
- **JDBC thuần thay vì JPA** → thấy rõ ranh giới mapping; JPA che mất bài học này (bàn ở [docs 07](docs/07-anti-patterns.md)).
- **Multi-module thay vì 1 module nhiều package** → biên giới được *trình biên dịch* ép, không chỉ bằng kỷ luật.
- **ArchUnit** → biến nguyên tắc thành test, chống xói mòn kiến trúc theo thời gian.

---

## 7. Cấu trúc thư mục
```
hexagonal/
├── pom.xml                     # parent: quản lý version, danh sách module
├── mvnw / mvnw.cmd             # Maven Wrapper (chỉ cần JDK)
├── domain/                     # lõi nghiệp vụ thuần
├── application/                # use case + ports (in/out)
├── adapter-in-rest/            # driving: REST
├── adapter-in-cli/             # driving: CLI
├── adapter-out-persistence-inmemory/   # driven: RAM
├── adapter-out-persistence-jdbc/       # driven: H2/JDBC
├── bootstrap/                  # composition root + main()
├── architecture-tests/         # ArchUnit
└── docs/                       # tài liệu học (đọc theo lộ trình ở mục 3)
```
