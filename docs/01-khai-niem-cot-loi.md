# 01 — Khái niệm cốt lõi: Hexagonal giải quyết vấn đề gì?

## Vấn đề muôn thuở

Hãy nhìn một service "bình thường" mà ta thấy khắp nơi:

```java
class TransferService {
    @Autowired JpaAccountRepository repo;     // Spring + JPA
    @Autowired KafkaTemplate kafka;           // Kafka
    public void transfer(TransferRequestDto dto) {        // DTO của tầng web
        AccountEntity from = repo.findById(dto.getFrom()); // entity JPA
        if (from.getBalance().compareTo(dto.getAmount()) < 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT); // lỗi HTTP!
        ...
        kafka.send("transfers", ...);
    }
}
```

Quy tắc nghiệp vụ ("không được rút quá số dư") bị **trộn lẫn** với: Spring, JPA, HTTP, Kafka, DTO web.
Hệ quả:
- **Khó test**: muốn test một quy tắc số học, phải dựng Spring context + DB + Kafka.
- **Khó đổi công nghệ**: đổi JPA→MongoDB, REST→gRPC, Kafka→RabbitMQ ⇒ phải mổ vào nghiệp vụ.
- **Nghiệp vụ bị "ô nhiễm"**: đọc code không thấy nghiệp vụ, chỉ thấy framework.
- **Framework quyết định kiến trúc**, chứ không phải bài toán quyết định.

> Câu hỏi của Alistair Cockburn (2005, người đặt ra "Ports & Adapters"): *làm sao để cùng một logic
> nghiệp vụ có thể bị điều khiển bởi người dùng, bởi test tự động, bởi một script — và nói chuyện được
> với DB thật, với bộ giả lập, với file — mà không phải sửa chính nó?*

## Ba ý tưởng cốt lõi

### 1) Tách "cái gì" khỏi "bằng cách nào"
Lõi (domain + use case) định nghĩa **CÁI GÌ** hệ thống làm (chuyển tiền, kiểm tra số dư).
Adapter định nghĩa **BẰNG CÁCH NÀO** thế giới tương tác (qua HTTP? CLI? lưu ở Postgres? H2?).
Lõi không được biết "bằng cách nào".

Trong dự án này, mở [`SendMoneyService`](../application/src/main/java/com/acme/bank/application/service/SendMoneyService.java):
nó nói về `Account`, `Money`, `withdraw`, `deposit` — **không một chữ** HTTP/SQL/Kafka.

### 2) Mọi phụ thuộc trỏ VÀO TRONG
Đây là luật bất biến (xem [02 — Quy tắc phụ thuộc](02-quy-tac-phu-thuoc.md)). Lõi ở trung tâm và
**không phụ thuộc gì**. Càng ra ngoài (adapter) càng "dễ thay" và phụ thuộc vào trong.

### 3) Ranh giới là PORT (interface), giao tiếp qua ADAPTER
- **Port**: một interface — "hợp đồng" tại ranh giới của lõi.
- **Adapter**: đoạn code dịch giữa thế giới bên ngoài và port.

Hai phía:
- **Driving/primary** (trái): có ai đó *lái* ứng dụng (người dùng qua REST, qua CLI, test...).
  → gọi vào **input port**.
- **Driven/secondary** (phải): ứng dụng *lái* ai đó (DB, message broker, dịch vụ ngoài).
  → application định nghĩa **output port**, adapter cài đặt.

## Vì sao gọi là "lục giác" (hexagon)?

**6 cạnh không có ý nghĩa gì đặc biệt.** Cockburn vẽ hình lục giác chỉ để:
- Có chỗ vẽ **nhiều port** ở nhiều cạnh (thay vì hình "phân lớp trên–dưới" gợi ý sai về thứ bậc).
- Nhấn mạnh **sự đối xứng**: bên trái (driving) và bên phải (driven) cùng là "thế giới ngoài",
  lõi nằm giữa, bình đẳng với mọi loại adapter.

Đừng sa đà đếm cạnh. Tên chuẩn xác hơn là **"Ports & Adapters"**.

## Phép thử "bạn đã hiểu bản chất chưa?"

Trả lời được những câu này tức là đã nắm cốt lõi (đáp án nằm rải rác trong các docs & code):

1. Vì sao `domain` và `application` trong dự án này **không có** dependency framework nào trong `pom.xml`?
2. Vì sao `LoadAccountPort` được **định nghĩa trong `application`** chứ không phải trong module adapter DB?
3. Vì sao `SendMoneyService` nhận `Clock` qua constructor thay vì gọi `LocalDateTime.now()`?
4. Test [`SendMoneyServiceTest`](../application/src/test/java/com/acme/bank/application/service/SendMoneyServiceTest.java)
   không cần Spring/DB — điều đó là *nhờ* đặc tính kiến trúc nào?

## Tóm tắt

Hexagonal = **bảo vệ nghiệp vụ khỏi công nghệ**, bằng cách đặt nghiệp vụ vào trung tâm, dựng các *port*
làm ranh giới, và đẩy mọi chi tiết công nghệ ra các *adapter* ở rìa. Phần thưởng: testable, thay-thế-được,
sống lâu hơn framework.

➡️ Tiếp theo: [02 — Quy tắc phụ thuộc](02-quy-tac-phu-thuoc.md)
