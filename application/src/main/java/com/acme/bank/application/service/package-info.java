/**
 * APPLICATION SERVICES — cài đặt các input port (use case) bằng cách ĐIỀU PHỐI domain + output ports.
 *
 * <p>Quy tắc sống còn: service chỉ nói chuyện qua {@code port.out} và thao tác trên {@code domain}.
 * Nó KHÔNG biết REST, SQL, Kafka, JSON là gì. Mỗi service thường là một "kịch bản mỏng":
 * tải aggregate → gọi hành vi nghiệp vụ → lưu trạng thái → phát sự kiện.</p>
 *
 * <p><b>Transaction boundary</b> nằm ở ĐÂY (mức một lời gọi use case). Trong dự án thuần này ta
 * điều phối khoá + lưu một cách tường minh; với Spring, ta chỉ cần gắn {@code @Transactional}
 * lên phương thức use case và để framework quản lý ranh giới giao dịch.</p>
 */
package com.acme.bank.application.service;
