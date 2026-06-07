# ADR-0004: Lõi (domain + application) thuần Java, không framework

- **Status**: Accepted
- **Ngày**: 2026-06-07

## Bối cảnh
Đây là dự án để *hiểu bản chất*. Nếu bê nguyên Spring vào, người học dễ nhầm "hexagonal = một cách dùng
Spring", và "phép màu" DI che mất cơ chế phụ thuộc thật sự.

## Quyết định
Giữ `domain` và `application` **không có dependency framework nào** (chỉ JDK + test). Tự ráp phụ thuộc
bằng tay trong [`CompositionRoot`](../../bootstrap/src/main/java/com/acme/bank/bootstrap/CompositionRoot.java).
Cung cấp tài liệu ánh xạ sang Spring ([docs/09](../09-enterprise-playbook.md)).

## Hệ quả
### Tích cực
- Người học THẤY rõ Dependency Injection thật sự là gì (chỉ là truyền tham số constructor).
- Lõi test mili-giây, không context.
- Chứng minh "hexagonal là *nguyên tắc*, không phải *thư viện*".
### Tiêu cực / đánh đổi
- Wiring tay tốn công hơn khi hệ lớn (Spring sinh ra để tự động hoá việc này).
- Khác với codebase doanh nghiệp điển hình ⇒ cần tài liệu nối (đã có docs/09).

## Phương án đã cân nhắc
- **Spring Boot từ đầu**: gần thực tế hơn, nhưng che mất cơ chế và kéo theo nhiều "magic" gây nhiễu việc học.
- **Quarkus/Micronaut**: tương tự Spring về mục tiêu; không thêm giá trị dạy học cốt lõi.
