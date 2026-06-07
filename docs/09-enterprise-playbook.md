# 09 — Enterprise Playbook: từ dự án học đến hệ thống cấp tập đoàn

Tài liệu này nối phần "thuần Java để học" với thực tế doanh nghiệp: Spring, giao dịch, microservices,
di trú, tổ chức đội, và quản trị kiến trúc.

---

## 1. Ánh xạ sang Spring Boot (giữ lõi vẫn sạch)

`CompositionRoot` của repo *chính là* việc Spring làm tự động. Ánh xạ:

| Thủ công (repo) | Spring Boot |
|---|---|
| `new SendMoneyService(...)` ở CompositionRoot | `@Bean` trong `@Configuration`, hoặc `@Service` |
| `new JdbcAccountPersistenceAdapter(ds)` | `@Repository`/`@Component` (driven adapter) |
| `BankRestApi` route thủ công | `@RestController` + `@PostMapping` (driving adapter) |
| `MoneyTransferProperties.withDefaultThreshold()` | `@ConfigurationProperties(prefix="bank.transfer")` |
| `new JdbcUrlDataSource(...)` | `DataSource` bean (HikariCP) auto-config |
| `Clock.systemUTC()` | `@Bean Clock clock()` |
| nhả/khoá thủ công + 2 lần update | `@Transactional` trên phương thức use case |

### Cách GIỮ `application`/`domain` 100% sạch annotation (khuyến nghị cho hexagonal nghiêm)

Đặt phần "biết Spring" ở module `bootstrap` (hoặc một `configuration` module), KHÔNG nhồi annotation vào lõi:

```java
// bootstrap (Spring) — tương đương CompositionRoot nhưng do Spring quản lý
@Configuration
class UseCaseConfig {

    @Bean
    SendMoneyUseCase sendMoneyUseCase(LoadAccountPort load, UpdateAccountStatePort update,
                                      AccountLock lock, DomainEventPublisher events,
                                      MoneyTransferProperties props, Clock clock) {
        return new SendMoneyService(load, update, lock, events, props, clock); // POJO thuần!
    }

    @Bean Clock clock() { return Clock.systemUTC(); }
}
```
`SendMoneyService` vẫn là POJO thuần — test không cần Spring, ArchUnit vẫn xanh. Đây là điểm mấu chốt:
**dùng Spring mà không để Spring rò vào nghiệp vụ.**

### Cách thực dụng (nhiều đội chấp nhận)
Gắn `@Service` lên `SendMoneyService`, `@Repository` lên adapter. Nhanh hơn, ít bean config. **Đánh đổi**:
`application` giờ `import org.springframework.stereotype.Service` — vi phạm tính thuần. Nếu chọn cách này,
hãy *cố ý* và nới luật ArchUnit cho đúng các annotation đó. Quyết định này nên ghi vào một
[ADR](adr/0003-thoa-hiep-transaction-va-spring.md).

### Spring Data JPA như một driven adapter
```java
interface SpringDataAccountRepository extends JpaRepository<AccountJpaEntity, Long> { }

@Repository
class JpaAccountPersistenceAdapter implements LoadAccountPort, UpdateAccountStatePort {
    private final SpringDataAccountRepository repo;
    public Account loadAccount(AccountId id) {
        AccountJpaEntity e = repo.findById(id.value()).orElseThrow(() -> new AccountNotFoundException(id));
        return AccountMapper.toDomain(e);   // MAP entity → domain (đừng để @Entity làm domain!)
    }
    ...
}
```
`AccountJpaEntity` (có `@Entity`) sống trong **adapter**, KHÔNG phải domain. Mapper là Anti-Corruption Layer.

---

## 2. Ranh giới giao dịch (transaction boundary)

`SendMoney` gọi `updateActivities` hai lần (nguồn + đích). Cần GỘP vào MỘT giao dịch. Ba lựa chọn:

1. **`@Transactional` trên use case** (phổ biến nhất với Spring). Đơn giản; đổi lại application phụ thuộc
   annotation Spring (xem mục 1, cách thực dụng).
2. **Decorator giao dịch ở ngoài lõi** (giữ lõi sạch): một lớp `@Transactional` trong bootstrap *bọc*
   use case thuần:
   ```java
   @Service @Primary
   class TransactionalSendMoney implements SendMoneyUseCase {
       private final SendMoneyUseCase delegate; // = SendMoneyService thuần
       @Transactional public boolean sendMoney(SendMoneyCommand c){ return delegate.sendMoney(c); }
   }
   ```
3. **Output port giao dịch** (`TransactionOperator`/`UnitOfWork`): lõi diễn đạt "chạy trong 1 giao dịch"
   bằng ngôn ngữ của mình; adapter cài đặt bằng `TransactionTemplate`. Sạch nhất về khái niệm, nhiều máy móc nhất.

Khuyến nghị: **(2)** nếu cần lõi tuyệt đối sạch; **(1)** nếu đội chấp nhận một coupling annotation đổi lấy
sự gọn gàng. Cả hai đều hợp lệ — miễn là *quyết định có chủ đích*.

---

## 3. Cross-cutting concerns (log, metric, trace, security, retry)

Đừng rải `log.info`/`@Timed`/retry khắp lõi. Đặt chúng ở rìa:
- **Decorator quanh port**: bọc một output port bằng lớp thêm logging/metrics/retry mà không đụng lõi.
  Ví dụ `LoggingLoadAccountPort implements LoadAccountPort` (delegate + log). Lõi không biết.
- **Driving adapter** lo authentication/authorization, rate-limit, correlation-id (các mối bận tâm "vận chuyển").
- **Observability** (Micrometer/OpenTelemetry): gắn ở adapter/bootstrap; truyền context qua, không nhồi vào domain.

Đây là ứng dụng đẹp của nguyên tắc: *mối bận tâm kỹ thuật → đặt sau ranh giới, dưới dạng adapter/decorator.*

---

## 4. Microservices & bounded contexts

- **Một bounded context → một lục giác → (thường) một service triển khai độc lập.** Bên trong mỗi service
  vẫn là ports & adapters.
- **Giao tiếp giữa service**: là **driven adapter** (HTTP client, message producer) cài đặt một output port
  do lõi định nghĩa (vd `FraudCheckPort`, `NotificationPort`). Service khác gọi vào qua **driving adapter**
  (REST controller, message consumer).
- **Domain event → integration event**: `MoneyTransferredEvent` (nội bộ) được một adapter dịch thành
  *integration event* và đẩy ra broker. Dùng **Outbox Pattern** để đảm bảo "ghi DB + phát event" nguyên tử:
  ghi event vào bảng outbox trong cùng giao dịch, một tiến trình riêng đẩy ra broker.
- **Nhất quán phân tán**: chuyển tiền liên-service ⇒ **saga** + bù trừ (compensation), không 2PC. Aggregate
  & domain event ([08](08-ddd-va-hexagonal.md)) là nền cho hướng này.

> Hexagonal **trực giao** với microservices: nó định hình *bên trong* mỗi service; microservices định hình
> *ranh giới triển khai* giữa các service. Đừng lẫn hai trục.

---

## 5. Mở rộng tầng lưu trữ

- `DataSource` → **HikariCP** (pool) trong sản phẩm; adapter không đổi (vẫn `javax.sql.DataSource`).
- **CQRS**: phía đọc (`GetAccountBalanceQuery`) có thể dùng **read model** riêng (view, bảng phi chuẩn hoá,
  Elasticsearch) tối ưu truy vấn, độc lập phía ghi. Ta đã *tách sẵn* query port để mở đường.
- **Sharding/đa vùng**: là chi tiết của driven adapter; lõi vô can.
- **Schema migration**: Flyway/Liquibase thay cho `JdbcSchema` thủ công của repo.

---

## 6. Tổ chức đội ngũ (Conway's Law)

> "Tổ chức thiết kế hệ thống sẽ tạo ra thiết kế sao chép cấu trúc giao tiếp của chính tổ chức đó."

- **Biên giới module = biên giới phân công.** Đội A sở hữu adapter REST, đội B sở hữu adapter persistence,
  đội C giữ domain/use case — làm song song, ít xung đột, nhờ ranh giới là interface.
- **Domain/application là "shared kernel"** cần quản trị chặt (ai cũng phụ thuộc nó). Đổi port = sự kiện
  có chủ đích, qua review/ADR.
- **Adapter là nơi đội mới "tập sự" an toàn** (rủi ro thấp, không đụng nghiệp vụ).
- Cân nhắc **team topologies**: stream-aligned team sở hữu trọn một bounded context (cả lục giác).

---

## 7. Chiến lược di trú từ legacy/monolith (Strangler Fig)

Bạn hiếm khi xây mới; thường phải "bóp nghẹt" hệ cũ dần:

1. **Bọc legacy sau một port.** Tạo output port theo nhu cầu nghiệp vụ mới; adapter đầu tiên *gọi vào code
   legacy*. Lõi mới không biết legacy xấu xí thế nào (ACL).
2. **Kéo logic vào domain dần.** Mỗi lần chạm một quy tắc, di chuyển nó từ legacy vào aggregate/use case,
   để legacy chỉ còn là kho dữ liệu.
3. **Dựng ArchUnit gate sớm**, ngay cả khi mới ở L1, để phần mới không nhiễm thói quen cũ.
4. **Thay adapter, không thay lõi.** Khi sẵn sàng đổi DB/giao thức, viết adapter mới cạnh adapter cũ, chuyển
   lưu lượng dần (như repo có 2 adapter persistence song song).
5. **Đo bằng test đặc tả (characterization tests)** để bảo toàn hành vi trong lúc tái cấu trúc.

---

## 8. Quản trị kiến trúc ở quy mô tổ chức (governance)

- **Reference architecture + starter template**: phát một repo mẫu (như repo này) để mọi đội khởi đầu nhất quán.
- **Fitness functions trong CI toàn tổ chức**: ArchUnit + SonarQube cổng chất lượng; build đỏ khi phá luật
  phụ thuộc — thay cho review kiến trúc thủ công (không scale).
- **ADR bắt buộc cho quyết định lớn** (xem [docs/adr](adr)); lưu cùng repo, version hoá.
- **Phân loại service theo độ phức tạp** (L0–L3, xem [06](06-khi-nao-dung-va-khong.md)) để không bắt CRUD gánh chi phí.
- **Chuẩn hoá KẾT QUẢ, không chuẩn hoá cấu trúc cứng**: yêu cầu "nghiệp vụ độc lập framework + ranh giới
  interface + có test kiến trúc", còn cách đạt để đội tự chọn.

---

## 9. Hiệu năng & chi phí thực tế (trả lời nghi ngờ thường gặp)

- **"Nhiều interface có chậm không?"** Không đáng kể — JIT khử ảo hoá (devirtualization) các lời gọi
  interface đơn cài đặt. Chi phí gián tiếp gần như bằng 0 ở runtime.
- **Chi phí thật là MAPPING** (domain↔persistence↔DTO): tốn CPU nhẹ + tốn *công viết code*. Đáng với hệ
  thống sống lâu; không đáng với CRUD mỏng.
- **Đổi lại**: chi phí *thay đổi* (đổi DB, thêm kênh, sửa quy tắc) giảm mạnh — nơi hexagonal hoàn vốn.

---

## 10. Checklist triển khai cấp tổ chức

- [ ] Có reference architecture + starter template dùng chung?
- [ ] Lõi (domain/application) không có dependency framework? (ép bằng module + ArchUnit)
- [ ] Mọi ranh giới ra ngoài là interface (port)?
- [ ] Transaction boundary được quyết định *có chủ đích* (mục 2)?
- [ ] Cross-cutting đặt ở adapter/decorator, không ở lõi?
- [ ] Domain event/outbox cho tích hợp giữa context?
- [ ] Fitness functions chạy trong CI?
- [ ] Phân loại service theo độ phức tạp (không over/under-engineer)?
- [ ] Quyết định lớn ghi vào ADR?

---

Bạn đã đi hết lộ trình. Hãy đọc thêm các [ADR mẫu](adr) để thấy cách *ghi lại* quyết định kiến trúc —
kỹ năng cốt lõi của người ra quyết định ở cấp cao.
