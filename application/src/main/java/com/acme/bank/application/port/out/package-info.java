/**
 * OUTPUT PORTS (phía DRIVEN / secondary) — trả lời "ứng dụng CẦN gì từ thế giới bên ngoài".
 *
 * <p>Đây là trái tim của <b>Dependency Inversion</b>: tầng application TỰ ĐỊNH NGHĨA các interface
 * (theo nhu cầu của chính nó, bằng ngôn ngữ của chính nó), còn adapter hạ tầng (DB, messaging, khoá...)
 * đi CÀI ĐẶT chúng. Kết quả: mũi tên phụ thuộc trỏ TỪ hạ tầng VÀO application — ngược với kiến trúc
 * phân lớp truyền thống (nơi business gọi xuống data access).</p>
 *
 * <p>Lưu ý nguyên tắc <b>Interface Segregation</b>: nhiều port HẸP, mỗi port một mục đích
 * ({@code LoadAccountPort}, {@code UpdateAccountStatePort}...) thay vì một "Repository" phình to.
 * Một class adapter có thể cài đặt NHIỀU port hẹp cùng lúc.</p>
 */
package com.acme.bank.application.port.out;
