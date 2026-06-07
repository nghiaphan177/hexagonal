# 03 — Ports & Adapters: phân loại đầy đủ

Đây là "từ vựng" bạn phải dùng chính xác khi bàn kiến trúc ở cấp cao. Dùng sai từ = lộ ngay là chưa nắm.

## Hai trục phân loại

### Trục 1: Driving (primary) vs Driven (secondary)
- **Driving / primary / "bên trái"**: tác nhân *khởi xướng* tương tác — lái ứng dụng.
  Ví dụ: người dùng qua REST, qua CLI, một bài test, một message consumer, một cron job.
- **Driven / secondary / "bên phải"**: thứ *bị ứng dụng điều khiển*.
  Ví dụ: database, message broker, email gateway, dịch vụ HTTP bên thứ ba, đồng hồ, khoá.

Mẹo nhớ: hỏi *"ai khởi xướng cuộc gọi?"*. Bên ngoài gọi vào ⇒ driving. Lõi gọi ra ⇒ driven.

### Trục 2: Port vs Adapter
- **Port**: một **interface** — hợp đồng tại ranh giới. *Khái niệm*, không phải công nghệ.
- **Adapter**: code **cài đặt/biên dịch** giữa công nghệ cụ thể và port. *Có* công nghệ.

Ghép hai trục:

|  | Port (interface) | Adapter (cài đặt) |
|---|---|---|
| **Driving (in)** | **Input port** = use case | Driving adapter dịch giao thức ngoài → gọi input port |
| **Driven (out)** | **Output port** = SPI lõi cần | Driven adapter cài đặt output port bằng công nghệ cụ thể |

## Ánh xạ vào dự án

### Input ports (driving) — "ứng dụng LÀM ĐƯỢC gì"
Thư mục [`application/port/in`](../application/src/main/java/com/acme/bank/application/port/in):

| Input port | Ý nghĩa | Driving adapter gọi nó |
|---|---|---|
| [`SendMoneyUseCase`](../application/src/main/java/com/acme/bank/application/port/in/SendMoneyUseCase.java) | chuyển tiền | REST `POST /transfers`, CLI `transfer` |
| [`DepositUseCase`](../application/src/main/java/com/acme/bank/application/port/in/DepositUseCase.java) | nạp tiền | REST `POST /accounts/{id}/deposit`, CLI `deposit` |
| [`GetAccountBalanceQuery`](../application/src/main/java/com/acme/bank/application/port/in/GetAccountBalanceQuery.java) | đọc số dư | REST `GET .../balance`, CLI `balance` |

Hai driving adapter cho **cùng** bộ input port:
[`BankRestApi`](../adapter-in-rest/src/main/java/com/acme/bank/adapter/in/rest/BankRestApi.java) và
[`BankCli`](../adapter-in-cli/src/main/java/com/acme/bank/adapter/in/cli/BankCli.java).
→ Bằng chứng: một use case, nhiều cách "lái".

### Output ports (driven) — "ứng dụng CẦN gì từ ngoài"
Thư mục [`application/port/out`](../application/src/main/java/com/acme/bank/application/port/out):

| Output port | Ý nghĩa | Driven adapter cài đặt |
|---|---|---|
| `LoadAccountPort` | nạp account | `InMemory...`, `Jdbc...` |
| `UpdateAccountStatePort` | ghi hoạt động mới | `InMemory...`, `Jdbc...` |
| `AccountLock` | khoá tài khoản | `InMemoryAccountLock` (bootstrap) |
| `DomainEventPublisher` | phát sự kiện | `LoggingDomainEventPublisher` (bootstrap) |

Hai driven adapter cho **cùng** cặp port lưu trữ:
[`InMemoryAccountPersistenceAdapter`](../adapter-out-persistence-inmemory/src/main/java/com/acme/bank/adapter/out/persistence/inmemory/InMemoryAccountPersistenceAdapter.java)
và [`JdbcAccountPersistenceAdapter`](../adapter-out-persistence-jdbc/src/main/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapter.java).
→ Bằng chứng: tráo hạ tầng không đụng lõi.

## 5 hiểu lầm thường gặp (sửa ngay)

### 1. "Port là một class" — SAI
Port là **interface**. ArchUnit trong dự án này ép điều đó:
`output_port_phai_la_interface`. Class cài đặt là *adapter*, không phải *port*.

### 2. "Mỗi adapter một port, một port một adapter" — SAI
- **Một adapter cài nhiều port**: `InMemoryAccountPersistenceAdapter implements LoadAccountPort, UpdateAccountStatePort`.
- **Một port nhiều adapter**: `LoadAccountPort` có cả bản in-memory lẫn JDBC.

### 3. "Output port nên là một `Repository` to chứa mọi thứ" — SAI (Interface Segregation)
Ta tách `LoadAccountPort` và `UpdateAccountStatePort` riêng. Vì sao? Use case đọc-thuần
(`GetAccountBalanceService`) chỉ cần `LoadAccountPort` — không nên buộc nó biết về `update`. Port **hẹp**,
theo nhu cầu *thực* của từng use case (xem [anti-patterns #4](07-anti-patterns.md)).

### 4. "Adapter chứa một chút logic nghiệp vụ cho tiện" — SAI
Adapter chỉ **dịch** (translate). Quy tắc nghiệp vụ thuộc domain/use case. Trong
[`BankRestApi`](../adapter-in-rest/src/main/java/com/acme/bank/adapter/in/rest/BankRestApi.java), việc duy nhất
nó làm là: đọc HTTP → gọi input port → ánh xạ exception miền sang mã HTTP (404/409/422). Không kiểm tra số dư.

### 5. "Input port với use case là hai thứ khác nhau" — phần lớn trường hợp là MỘT
Trong dự án này, *input port = use case interface*. Một số biến thể tách "incoming port" và "use case
interface" nhưng với đa số hệ thống, gộp làm một là đủ và đỡ rối.

## Một cách gọi tên gói (package) gợi ý

Cấu trúc package của dự án tự nó là tài liệu:
```
com.acme.bank
├── domain                         # lõi
├── application
│   ├── port.in                    # input ports (use case)
│   ├── port.out                   # output ports (SPI)
│   └── service                    # cài đặt use case
└── adapter
    ├── in.rest / in.cli           # driving adapters
    └── out.persistence.jdbc/...   # driven adapters
```
Nhìn package là biết ngay vai trò mỗi class trong lục giác. Quy ước này quan trọng ở quy mô lớn.

## Tóm tắt

- 2 trục: **driving/driven** × **port/adapter**.
- **Input port** = use case (driving). **Output port** = SPI lõi cần (driven).
- Port là **interface hẹp**; adapter là **bản dịch** mang công nghệ.
- 1 adapter ↔ nhiều port, 1 port ↔ nhiều adapter — đều hợp lệ và hữu ích.

➡️ Tiếp theo: [05 — Chiến lược kiểm thử](05-chien-luoc-kiem-thu.md) (phần thưởng lớn nhất của kiến trúc này)
