# 04 — Hexagonal vs Layered vs Onion vs Clean (và sự thật ít người nói)

Ở cấp ra quyết định, bạn phải biết các kiến trúc "họ hàng" này khác/giống nhau ở đâu, để không tranh cãi vô bổ.

## Layered / N-tier (kiến trúc phân lớp truyền thống)

```
[ Presentation ] → [ Business / Service ] → [ Data Access ] → [ DB ]
        phụ thuộc trỏ XUỐNG DƯỚI
```
- Mỗi lớp gọi xuống lớp dưới. **Business phụ thuộc Data Access** (và thường cả DB schema).
- **Vấn đề chí mạng**: nghiệp vụ phụ thuộc chi tiết lưu trữ. Đổi DB ⇒ ảnh hưởng nghiệp vụ. Test nghiệp vụ ⇒
  cần DB. Đây chính là cái Hexagonal sinh ra để sửa.
- Vẫn ổn cho CRUD đơn giản, nhưng đuối khi nghiệp vụ phức tạp.

## Hexagonal / Ports & Adapters (Alistair Cockburn, 2005)
- Nhấn mạnh **sự đối xứng**: driving (trái) và driven (phải) đều là "ngoài"; lõi ở giữa.
- Khái niệm trung tâm: **port** (interface ở ranh giới) + **adapter** (bản dịch).
- Không quy định bên trong lõi tổ chức ra sao.

## Onion Architecture (Jeffrey Palermo, 2008)
```
( ngoài ) Infrastructure / UI / Tests
   ( ) Application Services
      ( ) Domain Services
         ( • ) Domain Model (tâm)
   phụ thuộc trỏ VÀO TÂM
```
- Các vòng tròn đồng tâm, **phụ thuộc trỏ vào trong**, domain model ở tâm.
- Thực chất = cùng "dependency rule" như hexagonal, chỉ nhấn vào **mô hình miền ở trung tâm** và phân tầng
  domain/application rõ hơn.

## Clean Architecture (Robert C. Martin, 2012)
```
( ngoài ) Frameworks & Drivers (Web, DB, UI)
   ( ) Interface Adapters (Controllers, Presenters, Gateways)
      ( ) Use Cases (Application Business Rules)
         ( • ) Entities (Enterprise Business Rules)
```
- Cũng **dependency rule** trỏ vào trong. Nhấn mạnh **Use Case Interactors** và "ranh giới" qua interface
  (Input/Output boundary, Presenter). Vốn từ chi tiết hơn (Interactor, Presenter, Gateway).

## Sự thật ít người nói thẳng

> **Hexagonal, Onion, và Clean về cốt lõi là CÙNG MỘT Ý TƯỞNG**: đặt nghiệp vụ ở trung tâm, dùng
> *Dependency Inversion* để mọi phụ thuộc trỏ vào trong, và đẩy công nghệ ra rìa qua interface.

Khác nhau chủ yếu là **trọng tâm & từ vựng**:

| | Đơn vị ranh giới | Nhấn mạnh | Có nói cách tổ chức bên trong? |
|---|---|---|---|
| **Hexagonal** | Port + Adapter | đối xứng driving/driven | Không |
| **Onion** | Vòng đồng tâm | domain model ở tâm | Có (domain vs application services) |
| **Clean** | Vòng + Boundary/Interactor | luồng use case, Presenter | Có (Entities/UseCases/Adapters) |
| **Layered** | Tầng xếp chồng | đơn giản | Có, nhưng phụ thuộc trỏ XUỐNG (sai hướng) |

Dự án này "ráp" theo tinh thần: **port/adapter (hexagonal) + lõi domain ở tâm (onion) + use case là input
port (clean)**. Đó là cách phần lớn hệ thống thực tế làm — trộn cái hay của cả ba, gọi chung là
"kiến trúc hướng miền, đảo phụ thuộc".

## So với kiến trúc khác hẳn

- **Layered truyền thống**: khác về *hướng phụ thuộc* (xuống vs vào trong). Đây là khác biệt thực chất.
- **MVC / MVVM**: là mẫu **trình bày (UI)**, không cùng phạm trù. MVC nằm gọn *trong* một driving adapter.
- **Microservices**: là kiểu **triển khai/biên giới phân tán**, trực giao với hexagonal — mỗi microservice
  *nên* có kiến trúc hexagonal bên trong (xem [09](09-enterprise-playbook.md)).
- **CQRS / Event Sourcing**: là mẫu *mô hình hoá* phía trong; lắp tốt vào hexagonal (input port tách
  command/query — ta đã làm với `GetAccountBalanceQuery`).

## Khi tư vấn cho lãnh đạo/đội ngũ, nói thế này

- "Đừng tranh cãi Hexagonal vs Clean vs Onion — chúng cùng một luật phụ thuộc. Hãy chọn **bộ từ vựng đội
  đã quen**, rồi nhất quán."
- "Điều thực sự quan trọng không phải cái tên, mà là: (1) nghiệp vụ có độc lập framework không, (2) ranh
  giới có là interface không, (3) có *ép* được quy tắc phụ thuộc không (ArchUnit/module)."
- "Layered truyền thống không 'sai' — nó *đủ* cho CRUD. Vấn đề chỉ xuất hiện khi nghiệp vụ phức tạp."

➡️ Tiếp theo: [07 — Anti-patterns](07-anti-patterns.md)
