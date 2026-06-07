# 02 — Quy tắc phụ thuộc & Dependency Inversion (trái tim của kiến trúc)

Nếu chỉ được nhớ MỘT điều về hexagonal, hãy nhớ điều này:

> **Mọi phụ thuộc về mã nguồn (import) chỉ được trỏ TỪ NGOÀI VÀO TRONG. Lõi không bao giờ trỏ ra ngoài.**

## Hai chiều "phụ thuộc" dễ gây nhầm

Phải tách bạch:
- **Chiều phụ thuộc mã nguồn (compile-time `import`)**: A `import` B ⇒ A phụ thuộc B.
- **Chiều luồng điều khiển (runtime)**: ai gọi ai lúc chạy.

Hexagonal nói về **chiều phụ thuộc mã nguồn**. Luồng điều khiển có thể đi ra ngoài (use case gọi DB),
nhưng *import* thì luôn trỏ vào trong. Cơ chế làm được điều "ngược đời" này là **Dependency Inversion**.

## Phía driving: phụ thuộc trỏ vào trong một cách tự nhiên

`adapter-in-rest` `import` `application.port.in.SendMoneyUseCase`. Adapter phụ thuộc lõi. Lõi **không**
biết adapter REST tồn tại. Tự nhiên, không cần mẹo gì.

```
adapter-in-rest  ──import──▶  application (SendMoneyUseCase)   ✔ trỏ vào trong
```

## Phía driven: phải ĐẢO phụ thuộc

Vấn đề: use case *cần* lưu dữ liệu — tức là cần gọi DB. Nếu làm ngây thơ:

```
application  ──import──▶  adapter-jdbc   ✘ trỏ RA NGOÀI (vi phạm!)
```

Giải pháp **Dependency Inversion Principle (DIP)**: application **tự định nghĩa** interface mà nó cần
(theo ngôn ngữ của chính nó), rồi để adapter **cài đặt** interface đó.

```
application định nghĩa:  interface LoadAccountPort { Account loadAccount(AccountId id); }

adapter-jdbc  ──implements/import──▶  application (LoadAccountPort)   ✔ trỏ vào trong
```

Mũi tên phụ thuộc giờ trỏ **từ adapter vào application** — dù *lúc chạy*, application mới là bên gọi
xuống adapter. Luồng điều khiển ra ngoài, nhưng phụ thuộc mã nguồn vào trong. Đó là "đảo phụ thuộc".

Xem tận mắt:
- Port định nghĩa trong lõi: [`LoadAccountPort`](../application/src/main/java/com/acme/bank/application/port/out/LoadAccountPort.java)
- Adapter cài đặt: [`JdbcAccountPersistenceAdapter`](../adapter-out-persistence-jdbc/src/main/java/com/acme/bank/adapter/out/persistence/jdbc/JdbcAccountPersistenceAdapter.java)
  `implements LoadAccountPort` (adapter `import` lõi, không ngược lại).

### Điểm tinh tế: port thuộc về NGƯỜI DÙNG nó, không thuộc về người cài đặt

`LoadAccountPort` đặt trong `application` (người *dùng*), **không** đặt trong module DB (người *cài đặt*).
Vì interface phản ánh **nhu cầu của application** ("cho tôi một Account theo id"), không phản ánh khả năng
của một DB cụ thể. Đây là khác biệt sâu sắc với "repository interface nằm trong tầng data".

## Ép quy tắc bằng 2 lớp phòng thủ

### Lớp 1 — Cấu trúc module (trình biên dịch ép)
`domain/pom.xml` **không khai báo** dependency nào. `application/pom.xml` chỉ khai báo `domain`. Vậy nên
Spring/JDBC **không có trên classpath** của lõi — bạn *không thể* import chúng dù muốn. Đây là sức mạnh
của multi-module so với "một module nhiều package": biên giới do **build system** ép, không chỉ do kỷ luật.

### Lớp 2 — Fitness functions (ArchUnit ép)
Trong cùng một module thì trình biên dịch không cứu được bạn (mọi package thấy nhau). Khi đó dùng ArchUnit.
Xem [`HexagonalArchitectureTest`](../architecture-tests/src/test/java/com/acme/bank/archtest/HexagonalArchitectureTest.java):

```java
noClasses().that().resideInAPackage("com.acme.bank.domain..")
    .should().dependOnClassesThat().resideInAnyPackage(
        "com.acme.bank.application..", "com.acme.bank.adapter..",
        "java.sql..", "org.springframework..", ...);
```

Nếu ai đó lỡ `import org.springframework...` vào domain, **CI báo đỏ ngay**. Quy tắc trên giấy trở thành
ràng buộc thực thi được — chống "architecture erosion" (kiến trúc bị bào mòn dần qua hàng trăm commit).

## "Stable Dependencies Principle"

Xếp theo độ ổn định (ít thay đổi):
```
domain  >  application  >  adapter  >  bootstrap
(ổn định nhất)                         (dễ đổi nhất)
```
Nguyên tắc: **chỉ phụ thuộc vào thứ ổn định hơn mình**. `adapter` (hay đổi) phụ thuộc `domain` (ít đổi) —
hợp lý. Nếu `domain` phụ thuộc `adapter` thì mỗi lần đổi DB lại rung chuyển nghiệp vụ — vô lý. Quy tắc
phụ thuộc chính là hiện thực hoá nguyên tắc này.

## Vì sao `Clock` được tiêm vào thay vì gọi `now()`?

`LocalDateTime.now()` là một phụ thuộc ẩn vào "đồng hồ hệ thống" — một thứ bên ngoài, phi tất định.
Trong [`SendMoneyService`](../application/src/main/java/com/acme/bank/application/service/SendMoneyService.java)
ta tiêm `java.time.Clock`. Test bơm `Clock.fixed(...)` ⇒ kết quả tất định. Đây là dạng "đảo phụ thuộc"
áp cho cả thời gian: ngay cả "hiện tại là mấy giờ" cũng là đầu vào, không phải hiệu ứng lề ẩn.

## Tóm tắt

- Một luật duy nhất: **import luôn trỏ vào trong**.
- Phía driven dùng **DIP**: lõi định nghĩa output port, adapter cài đặt ⇒ đảo chiều phụ thuộc.
- Port thuộc về **người dùng** (application), không thuộc người cài đặt (adapter).
- Ép bằng **module boundaries** (compile-time) + **ArchUnit** (test-time).

➡️ Tiếp theo: [03 — Ports & Adapters: phân loại đầy đủ](03-ports-va-adapters.md)
