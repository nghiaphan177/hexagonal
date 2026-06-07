/**
 * DRIVEN ADAPTER — lưu trữ bằng DB quan hệ (H2) qua JDBC THUẦN.
 *
 * <p>Cài đặt cùng cặp port với bản in-memory. Điểm cốt lõi: code ở đây chỉ phụ thuộc {@code java.sql}/
 * {@code javax.sql}; H2 chỉ là driver ở RUNTIME (đăng ký qua ServiceLoader). Nghĩa là ngay cả lựa chọn
 * CSDL cũng "swappable" — đổi driver + URL là xong, không sửa code adapter.</p>
 *
 * <p>Có lớp MAPPER (đọc/ghi {@code ResultSet} ⟷ {@link com.acme.bank.domain.Account}) để mô hình bảng
 * không xâm nhập vào miền, và {@code PersistenceException} để nuốt {@code SQLException} (checked) —
 * giữ cho hợp đồng port sạch, không lộ chi tiết hạ tầng.</p>
 */
package com.acme.bank.adapter.out.persistence.jdbc;
