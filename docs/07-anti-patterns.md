# 07 — Anti-patterns: 12 lỗi âm thầm giết chết kiến trúc

Biết cái SAI quan trọng ngang biết cái đúng. Dưới đây là các lỗi gặp nhiều nhất, kèm "mùi" nhận biết,
vì sao hại, và cách sửa (đối chiếu với code trong repo).

---

### 1. Anemic Domain Model (mô hình miền thiếu máu)
**Mùi**: domain chỉ toàn getter/setter; mọi logic nằm trong `*Service`.
**Hại**: bất biến không được bảo vệ ở một nơi; ai cũng có thể set `balance` bậy; nghiệp vụ tản mát.
**Sửa**: nhồi hành vi vào aggregate. Xem [`Account`](../domain/src/main/java/com/acme/bank/domain/Account.java):
không có `setBalance`; chỉ có `withdraw/deposit` tự kiểm tra bất biến.

### 2. Dùng JPA Entity làm Domain Model
**Mùi**: `@Entity @Table` ngay trên class `Account`; domain phụ thuộc `jakarta.persistence`.
**Hại**: ORM rò rỉ vào lõi (lazy-loading, no-arg constructor bắt buộc, mapping chi phối thiết kế); không
còn độc lập công nghệ.
**Sửa**: tách "persistence model" khỏi "domain model" + mapper. Ta làm đúng vậy trong
[`JdbcAccountPersistenceAdapter`](../adapter-out-persistence-jdbc/src/main/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapter.java)
(đọc `ResultSet` → dựng `Account`). ArchUnit chặn `jakarta..` trong domain.

### 3. Generic Repository `Repository<T, ID>` làm output port
**Mùi**: một interface `save/findById/findAll/delete` xài cho mọi aggregate.
**Hại**: vi phạm Interface Segregation; lộ ra thao tác use case không cần; mời gọi "dùng đại". Tên theo
kỹ thuật (`save`) thay vì ý định.
**Sửa**: port **hẹp, theo ý định**. Ta tách [`LoadAccountPort`](../application/src/main/java/com/acme/bank/application/port/out/LoadAccountPort.java)
và `UpdateAccountStatePort`; tên `updateActivities` nói *ý định*, không phải `save`.

### 4. Fat Port / God Interface
**Mùi**: một input port `BankService` với 20 phương thức.
**Hại**: mọi driving adapter và mọi test phải biết cả 20 thứ; khó hiểu phạm vi.
**Sửa**: một use case = một port nhỏ (`SendMoneyUseCase`, `DepositUseCase`, `GetAccountBalanceQuery`).

### 5. Lõi phụ thuộc framework
**Mùi**: `@Component`, `@Transactional`, `@Autowired`, `@Value` trong domain/use case.
**Hại**: lõi trói vào Spring; test cần context; nâng cấp framework = rủi ro nghiệp vụ.
**Sửa**: giữ lõi thuần (như repo này). Nếu dùng Spring, chỉ gắn annotation ở adapter/bootstrap, hoặc
dùng `@Configuration` ngoài để khai báo bean (xem [09](09-enterprise-playbook.md)).

### 6. Logic nghiệp vụ trong adapter
**Mùi**: controller kiểm tra `if (amount > balance)`; repository tính phí.
**Hại**: nghiệp vụ rò ra rìa, trùng lặp, không được test ở tầng rẻ.
**Sửa**: adapter chỉ *dịch*. So sánh [`BankRestApi`](../adapter-in-rest/src/main/java/com/acme/bank/adapter/in/rest/BankRestApi.java):
nó chỉ map HTTP↔port và exception↔status; quyết định "đủ tiền hay không" thuộc `Account`/use case.

### 7. DTO của web/đầu vào rò vào lõi
**Mùi**: use case nhận `TransferHttpRequest` (có annotation Jackson) làm tham số.
**Hại**: lõi phụ thuộc hình dạng JSON/giao thức; đổi API = đụng nghiệp vụ.
**Sửa**: adapter dịch DTO → **command của application** (`SendMoneyCommand`), là kiểu thuần do lõi sở hữu.

### 8. Output port trả về kiểu hạ tầng
**Mùi**: `Optional<AccountEntity> findById(...)`, hay trả `ResultSet`, `JsonNode`.
**Hại**: kiểu hạ tầng rò vào lõi qua "cửa sau" là kiểu trả về.
**Sửa**: port trả **kiểu miền** (`Account`). Adapter chịu trách nhiệm map. Xem chữ ký các port out.

### 9. Gọi `now()` / `random()` / static I/O trong domain
**Mùi**: `LocalDateTime.now()`, `UUID.randomUUID()`, `System.getenv()` rải trong lõi.
**Hại**: phi tất định, khó test, phụ thuộc ẩn vào môi trường.
**Sửa**: biến chúng thành **đầu vào/port**. Ta tiêm `java.time.Clock` vào
[`SendMoneyService`](../application/src/main/java/com/acme/bank/application/service/SendMoneyService.java);
test bơm `Clock.fixed(...)`.

### 10. Quá liều: hexagonal cho app CRUD thuần
**Mùi**: 6 module, 4 lớp mapping cho một app "thêm/sửa/xoá danh mục".
**Hại**: chi phí nhàng giờ cho thứ không có nghiệp vụ; đội ghét kiến trúc.
**Sửa**: cân nhắc theo [06 — Khi nào dùng/không](06-khi-nao-dung-va-khong.md). Không phải mọi service đều
xứng đáng full hexagonal.

### 11. "Hexagonal" nhưng không AI ÉP biên giới
**Mùi**: chia package `domain/adapter` trong **một module**, không có test kiến trúc.
**Hại**: kỷ luật con người bào mòn sau vài tháng/vài chục dev; rồi domain `import` adapter lúc nào không hay.
**Sửa**: ép bằng **module boundaries** (như repo này) hoặc tối thiểu **ArchUnit**. Quy tắc không được ép =
quy tắc sẽ bị phá.

### 12. Use case gọi thẳng vào class service khác / phụ thuộc cụ thể
**Mùi**: `SendMoneyService` `new DepositService(...)` hay `@Autowired DepositServiceImpl`.
**Hại**: trói use case vào *cài đặt cụ thể*; mất khả năng thay thế/test.
**Sửa**: phụ thuộc **interface** (port). Trong repo, mọi phụ thuộc của service đều là port, tiêm qua
constructor ở [`CompositionRoot`](../bootstrap/src/main/java/com/acme/bank/bootstrap/CompositionRoot.java).

---

## "Mùi" tổng quát để soi nhanh một codebase

- `import org.springframework` / `jakarta.persistence` xuất hiện trong package `domain` → 🚩
- Aggregate có `setX(...)` công khai cho thuộc tính bất biến → 🚩
- Output port tên `save/find/query` thay vì theo ý định → 🚩 (nhẹ)
- Test nghiệp vụ phải `@SpringBootTest` / cần DB → 🚩
- Controller dài, chứa `if` nghiệp vụ → 🚩
- Không có bài test kiến trúc nào → 🚩 (ở quy mô đội lớn)

➡️ Tiếp theo: [08 — DDD & Hexagonal](08-ddd-va-hexagonal.md)
