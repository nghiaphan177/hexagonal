# 06 — Khung ra quyết định: KHI NÀO dùng Hexagonal, khi nào KHÔNG

Đây là tài liệu "tư duy cấp tập đoàn". Một chuyên gia không nói "luôn dùng hexagonal" — mà biết **cân đo
đánh đổi** và quyết định theo từng bối cảnh.

## Hexagonal "tính phí" gì? (chi phí phải thừa nhận)

1. **Nhiều file & gián tiếp hơn**: port + adapter + mapper + command. Một thao tác đơn giản đi qua vài lớp.
2. **Phí mapping**: dịch giữa domain model ↔ persistence model ↔ DTO. Tốn code, dễ nản nếu nghiệp vụ mỏng.
3. **Đường cong học tập**: dev mới phải hiểu "vì sao port ở application chứ không ở adapter".
4. **Cám dỗ over-engineer**: dễ tạo abstraction cho thứ chỉ có một cài đặt mãi mãi.

> Nguyên tắc: **chi phí kiến trúc chỉ đáng khi có ĐỘ PHỨC TẠP NGHIỆP VỤ hoặc TUỔI THỌ để khấu hao nó.**

## Khi nào NÊN dùng (điểm cộng càng nhiều càng nên)

- ✅ **Nghiệp vụ phức tạp**, nhiều quy tắc/bất biến (tài chính, bảo hiểm, logistics, y tế...).
- ✅ **Hệ thống sống lâu** (nhiều năm), sẽ trải qua nhiều thế hệ framework/DB.
- ✅ **Nhiều adapter**: cùng nghiệp vụ phục vụ REST + gRPC + message + batch; hoặc tích hợp nhiều hệ ngoài.
- ✅ **Yêu cầu test cao / pháp lý** (regulated): cần test nghiệp vụ nhanh, tách biệt, kiểm toán được.
- ✅ **Đội đông / nhiều đội**: cần biên giới rõ để chia việc song song, giảm xung đột.
- ✅ **Dự kiến thay hạ tầng**: di trú DB, đổi message broker, tách monolith → microservices.

## Khi nào KHÔNG nên (hoặc dùng bản nhẹ)

- ❌ **CRUD thuần / "form over data"**: ít quy tắc; layered đơn giản hoặc thậm chí "active record" là đủ.
- ❌ **Prototype / PoC / hackathon**: tối ưu tốc độ ra mắt, không phải tuổi thọ.
- ❌ **Script/ETL/pipeline dữ liệu** một chiều: dòng dữ liệu là trung tâm, không phải quy tắc nghiệp vụ.
- ❌ **Pass-through service mỏng** (BFF, gateway, proxy): hầu như không có domain để bảo vệ.
- ❌ **Đội rất nhỏ + vòng đời ngắn**: chi phí gián tiếp không kịp khấu hao.

## Áp dụng có cấp độ (đừng nghĩ "tất cả hoặc không")

Bạn KHÔNG buộc phải full 8-module như demo này. Có một dải lựa chọn:

| Cấp độ | Mô tả | Hợp với |
|---|---|---|
| **L0 — Layered** | Controller → Service → Repository | CRUD đơn giản |
| **L1 — Ports trong 1 module** | 1 module, tách package domain/app/adapter + ArchUnit | đa số service nghiệp vụ vừa |
| **L2 — Multi-module** | tách domain/application/adapter thành module (như repo này) | nghiệp vụ phức tạp, đội lớn, sống lâu |
| **L3 — + đa adapter/CQRS/events** | nhiều driving/driven adapter, tách command/query | hệ thống lõi, tích hợp rộng |

Lời khuyên thực tế: **bắt đầu ở L1** (rẻ, vẫn có ranh giới + ArchUnit), **nâng lên L2/L3 khi nghiệp vụ đòi
hỏi**. Repo này cố tình ở L2/L3 để *dạy đầy đủ*, không phải để bảo "mọi service phải thế".

## Bảng chấm điểm nhanh (tự đánh giá một service)

Cho mỗi câu +1 nếu "đúng":
1. Có ≥ 5 quy tắc nghiệp vụ thật (không phải validate đầu vào)? ☐
2. Dự kiến sống > 2 năm? ☐
3. Có ≥ 2 loại đầu vào (REST, message, batch...) hoặc sẽ có? ☐
4. Có ≥ 2 hệ thống ngoài phải tích hợp (DB + broker + dịch vụ)? ☐
5. Có yêu cầu test/kiểm toán nghiêm? ☐
6. Có ≥ 3 dev cùng chạm vào? ☐
7. Khả năng đổi DB/broker/giao thức trong tương lai? ☐

- **0–2 điểm** → L0/L1 là đủ. Full hexagonal là over-engineering.
- **3–4 điểm** → L1, cân nhắc L2 cho phần lõi.
- **5–7 điểm** → L2/L3 xứng đáng.

## Góc nhìn cấp tập đoàn (khi bạn đặt chuẩn cho nhiều đội)

- **Đừng mandate "mọi repo phải hexagonal".** Hãy mandate **kết quả**: (a) nghiệp vụ độc lập framework ở
  các service-lõi, (b) ranh giới là interface, (c) có test kiến trúc. Cách đạt được để đội tự chọn theo L0–L3.
- **Cung cấp một "reference architecture" + template** (như repo này) để đội mới khỏi cãi nhau từ đầu.
- **Phân loại service**: lõi-nghiệp-vụ (đáng L2/L3) vs ngoại-vi/CRUD (L0/L1). Đừng bắt cái CRUD gánh chi phí.
- **Đo "architecture fitness" trong CI** toàn tổ chức (ArchUnit/Sonar) thay vì review thủ công.
- **Tính tổng chi phí sở hữu (TCO)**: chi phí ban đầu cao hơn, nhưng chi phí *thay đổi* về sau thấp hơn
  nhiều với hệ thống sống lâu — đó là nơi hexagonal thắng.

## Câu trả lời mẫu khi sếp hỏi "có nên dùng hexagonal cho dự án X?"

> "Phụ thuộc độ phức tạp nghiệp vụ và tuổi thọ. X là [lõi thanh toán, sống nhiều năm, tích hợp 4 hệ ngoài,
> 3 đội] → 6/7 điểm, nên dùng L2. Ngược lại, service [xuất báo cáo CRUD] chỉ nên L1. Ta sẽ chuẩn hoá *kết
> quả* (nghiệp vụ độc lập framework + test kiến trúc trong CI), không ép *cấu trúc* cứng nhắc cho mọi repo."

➡️ Tiếp theo: [09 — Enterprise Playbook](09-enterprise-playbook.md)
