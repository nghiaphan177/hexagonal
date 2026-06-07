# ADR-0002: Multi-module Maven để ÉP biên giới (thay vì 1 module nhiều package)

- **Status**: Accepted
- **Ngày**: 2026-06-07

## Bối cảnh
Quy tắc phụ thuộc (domain không biết adapter/framework) chỉ có giá trị nếu *được ép*. Trong một module
duy nhất, mọi package thấy nhau ⇒ kỷ luật con người sẽ bào mòn quy tắc theo thời gian (architecture erosion).

## Quyết định
Tách thành các module Maven riêng: `domain`, `application`, các `adapter-*`, `bootstrap`,
`architecture-tests`. `domain/pom.xml` không khai báo dependency; `application` chỉ phụ thuộc `domain`.
Bổ sung **ArchUnit** trong `architecture-tests` làm lớp phòng thủ thứ hai (cho các vi phạm *trong* một module).

## Hệ quả
### Tích cực
- **Trình biên dịch** ép biên giới: không thể import Spring/JDBC vào lõi vì chúng không trên classpath.
- ArchUnit bắt vi phạm tinh vi và chạy trong CI ⇒ chống xói mòn.
- Biên giới module = biên giới phân công đội (Conway).
### Tiêu cực / đánh đổi
- Nhiều `pom.xml`, build phức tạp hơn một module.
- Với hệ rất nhỏ, đây là chi phí thừa (xem [docs/06](../06-khi-nao-dung-va-khong.md): có thể bắt đầu ở L1 — 1 module + ArchUnit).

## Phương án đã cân nhắc
- **1 module, nhiều package + ArchUnit**: rẻ hơn, vẫn ép được bằng ArchUnit, nhưng không có rào *compile-time*.
  Là lựa chọn hợp lý cho hệ vừa; ta chọn multi-module vì đây là *reference architecture để dạy* và lõi đáng L2.
