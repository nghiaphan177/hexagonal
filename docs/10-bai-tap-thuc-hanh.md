# 10 — Bài tập thực hành lũy tiến (đọc xong phải LÀM mới thành chuyên gia)

Mỗi bài nêu *mục tiêu*, *gợi ý*, và *bài học rút ra*. Làm theo thứ tự; mỗi bài giữ cho `mvnw clean verify`
vẫn xanh (gồm ArchUnit). Đáp án không cho sẵn — vì làm được mới là học được.

## Mức 1 — Làm quen (củng cố nền)

### BT1. Thêm use case `WithdrawUseCase` (rút tiền mặt ra EXTERNAL)
- **Gợi ý**: soi `DepositUseCase`/`DepositService`. Rút là `account.withdraw(money, AccountId.EXTERNAL, now)`,
  nhớ xử lý trả về `false` (không đủ tiền). Thêm route REST + lệnh CLI.
- **Học**: thêm một input port không đụng các port khác; đối xứng deposit/withdraw.

### BT2. Thêm một driving adapter mới: đọc lệnh từ FILE
- **Gợi ý**: tạo `adapter-in-filebatch` đọc từng dòng `transfer 1 2 40` rồi gọi input port. Phụ thuộc *chỉ*
  `application`.
- **Học**: cùng lõi, thêm kênh vào thứ ba mà không sửa nghiệp vụ. Chạy lại `EndToEndIntegrationTest` mở rộng.

## Mức 2 — Đào sâu (thấy sức mạnh của port)

### BT3. Thêm output port `FraudCheckPort` (gọi "dịch vụ" ngoài)
- **Mục tiêu**: trước khi rút, `SendMoneyService` hỏi `fraudCheckPort.isAllowed(command)`; nếu không, ném
  `FraudDetectedException` (domain).
- **Gợi ý**: định nghĩa port ở `application.port.out`; cài đặt fake ở bootstrap (chặn chuyển > X hoặc tới
  danh sách đen). Tiêm vào service qua constructor + cập nhật `CompositionRoot`.
- **Học**: thêm một phụ thuộc ra ngoài (dịch vụ thứ ba) *đúng cách* — qua port, test bằng fake. Đây là khuôn
  mẫu tích hợp mọi hệ ngoài (KYC, tỷ giá, thông báo...).

### BT4. Biến Domain Event thành "aggregate-sourced"
- **Mục tiêu**: `Account` tự thu thập sự kiện (`registerEvent`), expose `pullDomainEvents()`; service kéo ra
  và publish sau khi lưu.
- **Học**: trường phái DDD-thuần cho domain event ([docs/08](08-ddd-va-hexagonal.md)); tách "phát sinh sự
  kiện" (domain) khỏi "gửi đi" (hạ tầng).

### BT5. Thêm ranh giới giao dịch thật
- **Mục tiêu**: gộp hai `updateActivities` của `SendMoney` vào MỘT giao dịch.
- **Gợi ý**: cách A — thêm output port `TransactionOperator { <T> T inTransaction(Supplier<T>) }`, cài đặt
  JDBC mở/commit/rollback một `Connection`. Cách B — (khi đã Spring hoá) dùng `@Transactional`.
- **Học**: hiện thực hoá thảo luận ở [ADR-0003](adr/0003-thoa-hiep-transaction-va-spring.md); thấy vì sao
  ranh giới giao dịch = ranh giới use case.

## Mức 3 — Cấp doanh nghiệp (đưa về thực tế)

### BT6. Spring-hoá mà GIỮ lõi sạch
- **Mục tiêu**: tạo module `bootstrap-spring` với `@Configuration` (như `CompositionRoot`), `@RestController`
  (thay `BankRestApi`), và một adapter Spring Data JPA cài `LoadAccountPort/UpdateAccountStatePort`.
- **Ràng buộc**: `domain` và `application` PHẢI vẫn không có annotation Spring. Chạy ArchUnit để chứng minh.
- **Học**: [docs/09 mục 1](09-enterprise-playbook.md) trong thực tế — dùng Spring mà không để Spring rò vào lõi.

### BT7. Siết thêm fitness function
- **Mục tiêu**: thêm luật ArchUnit: "domain không có setter public" (gợi ý: `methods().that().arePublic()
  .and().haveNameStartingWith("set").should().notBeDeclaredInClassesThat().resideInAPackage("..domain..")`),
  và "adapter class phải đặt tên `*Adapter` hoặc `*Controller`/`*Api`".
- **Học**: biến quy ước đội thành ràng buộc tự động.

### BT8. Multi-currency `Money`
- **Mục tiêu**: thêm `Currency` vào `Money`; cấm cộng/trừ khác loại tiền (ném exception).
- **Học**: quan sát thay đổi *chỉ* lan trong `domain` (và nơi tạo `Money`), không chạm adapter — bằng chứng
  của tính bao đóng.

### BT9. CQRS read model
- **Mục tiêu**: thêm một adapter đọc số dư từ bảng/`view` phi chuẩn hoá (read model) riêng cho
  `GetAccountBalanceQuery`, độc lập phía ghi.
- **Học**: tách command/query mở đường tối ưu đọc độc lập ([docs/09 mục 5](09-enterprise-playbook.md)).

### BT10. (Khó) Tách thành 2 bounded context giao tiếp qua sự kiện
- **Mục tiêu**: tách "Account A" và "Account B" thành hai context; chuyển tiền liên-context bằng
  saga + `MoneyTransferredEvent` (outbox), có bù trừ khi lỗi.
- **Học**: ranh giới aggregate → ranh giới giao dịch → eventual consistency phân tán
  ([docs/08](08-ddd-va-hexagonal.md), [docs/09 mục 4](09-enterprise-playbook.md)). Đây là cấp độ kiến trúc sư hệ thống.

## Tự đánh giá "đã thành chuyên gia chưa?"
Bạn có thể, mà không cần tra cứu:
- [ ] Giải thích vì sao output port nằm ở `application`, không ở adapter.
- [ ] Vẽ sơ đồ phụ thuộc và chỉ ra mọi mũi tên trỏ vào trong, kể cả phía driven (DIP).
- [ ] Quyết định một service cụ thể nên ở mức L0–L3 và bảo vệ lựa chọn bằng khung [docs/06](06-khi-nao-dung-va-khong.md).
- [ ] Chỉ ra 5 anti-pattern trong một codebase lạ và cách sửa.
- [ ] Spring-hoá mà giữ ArchUnit xanh.
- [ ] Viết một ADR cho một quyết định kiến trúc thật.

Làm hết BT1–BT10 và tick hết ô trên — bạn đã đủ nền để ra quyết định Hexagonal ở cấp tập đoàn.
