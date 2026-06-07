# ADR-0003: Cách xử lý ranh giới giao dịch & coupling với Spring

- **Status**: Accepted (cho dự án học); nêu rõ hướng đi cho sản phẩm
- **Ngày**: 2026-06-07

## Bối cảnh
`SendMoneyService` cập nhật hai tài khoản (gọi `updateActivities` hai lần). Hai lần ghi này cần nằm trong
MỘT giao dịch để tránh trạng thái nửa vời. Trong dự án học (thuần Java, không Spring), ta không có
`@Transactional`; mỗi `updateActivities` của adapter JDBC là auto-commit độc lập.

## Quyết định
- **Trong dự án học**: chấp nhận giới hạn (mỗi lần ghi một giao dịch), **ghi rõ trong Javadoc** của
  [`JdbcAccountPersistenceAdapter`](../../adapter-out-persistence-jdbc/src/main/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapter.java)
  và ở [docs/09 mục 2](../09-enterprise-playbook.md). Mục tiêu là dạy kiến trúc, không phải hệ giao dịch sản xuất.
- **Cho sản phẩm dùng Spring**: khuyến nghị **decorator `@Transactional` ở ngoài lõi** (giữ `application`
  sạch annotation), hoặc chấp nhận `@Transactional` ngay trên use case nếu đội ưu tiên gọn (đánh đổi: lõi
  phụ thuộc 1 annotation Spring — phải nới luật ArchUnit tương ứng).

## Hệ quả
### Tích cực
- Lõi giữ được tính thuần để dạy; hướng nâng cấp rõ ràng, có chủ đích.
### Tiêu cực / đánh đổi
- Bản học không an toàn giao dịch cho chuyển tiền thật ⇒ KHÔNG dùng nguyên trạng cho sản xuất.

## Phương án đã cân nhắc
1. **`@Transactional` trên use case**: gọn nhất, nhưng coupling annotation vào application.
2. **Decorator giao dịch ở bootstrap**: lõi sạch, thêm một lớp.
3. **Output port `TransactionOperator`/UnitOfWork**: sạch nhất về khái niệm, nhiều máy móc nhất.
→ Chọn (2) làm khuyến nghị mặc định; (1) chấp nhận được nếu *cố ý*.
