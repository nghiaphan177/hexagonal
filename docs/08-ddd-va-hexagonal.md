# 08 — Domain-Driven Design & Hexagonal: bổ trợ, không trùng

Hai khái niệm hay bị gộp. Phân biệt rõ:

- **Hexagonal** trả lời: *ranh giới giữa nghiệp vụ và thế giới ngoài đặt ở đâu, phụ thuộc trỏ chiều nào?*
  → Nó định hình **HÌNH DẠNG NGOÀI** của lục giác (port/adapter).
- **DDD** trả lời: *bên trong nghiệp vụ tổ chức thế nào để phản ánh đúng miền?*
  → Nó định hình **BÊN TRONG** lõi (aggregate, value object, domain event...).

Bạn có thể dùng hexagonal mà không DDD (miền đơn giản), và DDD lấp đầy phần ruột của hexagon. Chúng *khớp*
nhau rất tự nhiên.

## DDD chiến thuật (tactical) ↔ vị trí trong dự án

| Khái niệm DDD | Là gì | Trong repo |
|---|---|---|
| **Value Object** | giá trị bất biến, so theo giá trị | [`Money`](../domain/src/main/java/com/acme/bank/domain/Money.java), [`AccountId`](../domain/src/main/java/com/acme/bank/domain/AccountId.java) |
| **Entity** | có định danh, vòng đời | `Account` (định danh `AccountId`) |
| **Aggregate / Root** | cụm nhất quán, gác bất biến | [`Account`](../domain/src/main/java/com/acme/bank/domain/Account.java) + `Activity`, `ActivityWindow` |
| **Domain Event** | sự việc đã xảy ra (quá khứ) | [`MoneyTransferredEvent`](../domain/src/main/java/com/acme/bank/domain/MoneyTransferredEvent.java) |
| **Domain Service** | logic không thuộc về 1 aggregate | (ở đây logic gọn trong aggregate; nếu phức tạp hơn sẽ tách) |
| **Repository** | trừu tượng lưu trữ aggregate | = **output port** `LoadAccountPort`/`UpdateAccountStatePort` |
| **Factory** | dựng aggregate hợp lệ | `Account.withId(...)`, `Activity.newActivity(...)` |
| **Application Service** | điều phối use case (không phải domain) | `*Service` trong `application.service` |

> **Điểm khớp quan trọng**: "Repository" của DDD chính là **output port** của hexagonal. Nó *thuộc về lõi*
> (định nghĩa ở `application`), adapter hạ tầng cài đặt. Đây là lý do ta đặt `LoadAccountPort` ở `application`
> chứ không ở module DB.

## Aggregate & ranh giới giao dịch (bài học tinh tế)

Quy tắc DDD: **một giao dịch chỉ nên sửa MỘT aggregate**; nhất quán giữa nhiều aggregate là *eventual*
(qua domain event). Nhưng `SendMoney` của ta đụng **hai** `Account`. Vì sao chấp nhận?

- Ở quy mô nhỏ/một DB: gói cả hai trong một giao dịch (xem ghi chú transaction ở
  [`JdbcAccountPersistenceAdapter`](../adapter-out-persistence-jdbc/src/main/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapter.java)
  và [09](09-enterprise-playbook.md)).
- Ở quy mô lớn/phân tán (hai account ở hai service/DB khác nhau): KHÔNG khoá hai bên. Thay vào đó dùng
  **saga / eventual consistency**: rút ở nguồn → phát `MoneyTransferredEvent` → service đích nạp; bù trừ
  nếu lỗi. `MoneyTransferredEvent` trong repo chính là mầm mống cho hướng đi này.

→ Bài học: thiết kế aggregate quyết định ranh giới giao dịch, và ranh giới giao dịch quyết định bạn cần
khoá cục bộ hay saga phân tán. Đây là quyết định kiến trúc *bên trong* lục giác.

## DDD chiến lược (strategic) ↔ ranh giới lục giác

- **Bounded Context**: một ngữ cảnh có mô hình + ngôn ngữ nhất quán. **Một bounded context ≈ một lục giác
  ≈ (thường) một đơn vị triển khai/microservice.** Repo này là *một* bounded context "Banking core".
- **Ubiquitous Language**: từ vựng nghiệp vụ phản ánh thẳng vào code (`withdraw`, `deposit`, `Activity`,
  `baselineBalance`). Tên port/use case cũng theo ngôn ngữ nghiệp vụ, không theo kỹ thuật.
- **Context Mapping**: khi nhiều context nói chuyện, adapter chính là nơi đặt **Anti-Corruption Layer (ACL)** —
  dịch mô hình ngoài sang mô hình của ta để "ngôn ngữ lạ" không nhiễm vào lõi. Mọi mapper trong adapter
  out chính là ACL thu nhỏ.

## Domain Event: phát từ đâu?

Hai trường phái:
1. **Service phát** (như repo này): `SendMoneyService` gọi `eventPublisher.publish(new MoneyTransferredEvent(...))`.
   Đơn giản, dễ thấy.
2. **Aggregate ghi nhận, hạ tầng phát**: aggregate thu thập event (`pullDomainEvents()`), application/ORM
   phát khi commit. "DDD-thuần" hơn, tách bạch hơn, nhưng nhiều máy móc hơn.

Repo chọn (1) để dễ học; (2) là bước nâng cấp tự nhiên khi hệ thống lớn (đặc biệt với Spring
`@DomainEvents`/`ApplicationEventPublisher` hoặc outbox).

## Kết luận

- Hexagonal = vỏ (ranh giới & phụ thuộc). DDD = ruột (mô hình hoá miền). Dùng chung là combo mạnh nhất cho
  hệ thống nghiệp vụ phức tạp.
- "Repository" DDD = "output port" hexagonal. Aggregate quyết định ranh giới giao dịch.
- Một bounded context → một lục giác → (thường) một service. Adapter là nơi đặt Anti-Corruption Layer.

➡️ Tiếp theo: [09 — Enterprise Playbook](09-enterprise-playbook.md)
