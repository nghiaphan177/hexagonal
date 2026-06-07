# Architecture Decision Records (ADR)

**ADR** là một ghi chú ngắn, có version, lưu *cùng mã nguồn*, ghi lại **một quyết định kiến trúc quan
trọng**: bối cảnh, quyết định, và hệ quả/đánh đổi. Đây là công cụ cốt lõi của người ra quyết định ở cấp
cao — vì kiến trúc tốt không chỉ là *chọn đúng*, mà là *ghi lại VÌ SAO chọn*, để 2 năm sau (hoặc người kế
nhiệm) không phá nó vì "không hiểu tại sao".

## Vì sao cần ADR ở cấp tập đoàn?
- Quyết định kiến trúc tồn tại lâu hơn người ra quyết định và tài liệu wiki.
- Tránh "vòng lặp tranh cãi" lặp lại mỗi khi có người mới.
- Lưu *bối cảnh* (ràng buộc lúc đó) — điều mà code không thể hiện được.
- Cho phép *xem lại* quyết định khi bối cảnh đổi (Status: Superseded).

## Định dạng (theo Michael Nygard)
Mỗi ADR gồm: **Status · Bối cảnh · Quyết định · Hệ quả · Phương án đã cân nhắc.**
`Status` ∈ {Proposed, Accepted, Deprecated, Superseded by ADR-XXXX}.

## Danh sách (của chính dự án này — đọc như ví dụ mẫu)
- [ADR-0001](0001-chon-hexagonal-architecture.md) — Chọn Hexagonal cho lõi nghiệp vụ.
- [ADR-0002](0002-multi-module-de-ep-bien-gioi.md) — Multi-module Maven để *ép* biên giới.
- [ADR-0003](0003-thoa-hiep-transaction-va-spring.md) — Cách xử lý transaction & coupling Spring.
- [ADR-0004](0004-loi-thuan-java-khong-framework.md) — Lõi thuần Java, không framework.
- [ADR-0005](0005-jdbc-thuan-thay-vi-jpa.md) — JDBC thuần thay vì JPA (cho mục tiêu học).

> Mẹo: tạo ADR mới bằng cách copy một file ở đây, tăng số thứ tự, điền 5 mục. Giữ ngắn (1 trang).
