# ADR-0005: JDBC thuần thay vì JPA cho adapter lưu trữ

- **Status**: Accepted (cho mục tiêu học)
- **Ngày**: 2026-06-07

## Bối cảnh
Cần một driven adapter lưu trữ "dùng DB thật" để minh hoạ mapping và tính tráo-được. Lựa chọn giữa JPA/Hibernate
(phổ biến ở doanh nghiệp) và JDBC thuần.

## Quyết định
Dùng **JDBC thuần** + H2 cho adapter persistence (cạnh adapter in-memory). Code adapter chỉ phụ thuộc
`java.sql`/`javax.sql`; H2 chỉ là driver runtime.

## Hệ quả
### Tích cực
- **Ranh giới mapping hiện rõ**: đọc `ResultSet` → dựng `Account` bằng tay ⇒ người học thấy chính xác
  "anti-corruption" giữa bảng và domain.
- Không bị "magic" của ORM che mất bài học (lazy loading, dirty checking, entity = domain...).
- Nhẹ, build nhanh, ít phụ thuộc.
### Tiêu cực / đánh đổi
- Viết SQL/mapping tay nhiều hơn JPA cho CRUD.
- Khác lựa chọn phổ biến ở doanh nghiệp (JPA) ⇒ cần chỉ rõ cách dùng JPA *như một adapter* (đã có ở
  [docs/09 mục 1](../09-enterprise-playbook.md): `@Entity` sống trong adapter, có mapper, KHÔNG phải domain).

## Phương án đã cân nhắc
- **Spring Data JPA**: gần thực tế nhất, nhưng dễ dẫn tới anti-pattern "entity = domain" (xem
  [docs/07 #2](../07-anti-patterns.md)) và che mất bài học mapping. Phù hợp cho sản phẩm, không cho mục tiêu *dạy bản chất*.
- **jOOQ/MyBatis**: tốt, nhưng thêm một dependency mới để học mà không thêm giá trị khái niệm.
