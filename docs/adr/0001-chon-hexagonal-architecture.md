# ADR-0001: Chọn Hexagonal (Ports & Adapters) cho lõi nghiệp vụ

- **Status**: Accepted
- **Ngày**: 2026-06-07

## Bối cảnh
Lõi "ngân hàng" có quy tắc nghiệp vụ thật (bất biến số dư, ngưỡng chuyển), dự kiến sống lâu, sẽ phục vụ
nhiều kênh (REST, CLI, có thể message), và tích hợp nhiều hạ tầng (DB, khoá, phát sự kiện). Mục tiêu phụ:
dùng làm tài liệu học để đào tạo đội ngũ.

## Quyết định
Áp dụng Hexagonal Architecture: đặt nghiệp vụ ở trung tâm, định nghĩa **input port** (use case) và
**output port** (SPI), đẩy mọi công nghệ ra **adapter**. Mọi phụ thuộc trỏ vào trong.

## Hệ quả
### Tích cực
- Nghiệp vụ test được không cần hạ tầng (test nhanh, nhiều).
- Thay kênh vào / hạ tầng ra mà không đụng lõi (đã chứng minh bằng 2 driving + 2 driven adapter).
- Ranh giới rõ ⇒ chia việc theo đội dễ.
### Tiêu cực / đánh đổi
- Nhiều file & gián tiếp hơn; có phí mapping.
- Đường cong học tập cho dev mới.

## Phương án đã cân nhắc
- **Layered/N-tier truyền thống**: đơn giản hơn nhưng nghiệp vụ phụ thuộc tầng data; khó test, khó đổi DB.
  Bị loại vì độ phức tạp & tuổi thọ của lõi này (≥5/7 điểm theo khung [docs/06](../06-khi-nao-dung-va-khong.md)).
- **Clean/Onion**: tương đương về luật phụ thuộc; ta dùng từ vựng "ports & adapters" vì trực quan với đội.
