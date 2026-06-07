package com.acme.bank.adapter.out.persistence.jdbc;

/**
 * Bọc {@link java.sql.SQLException} (checked, đặc thù hạ tầng) thành unchecked.
 *
 * <p>Vì sao? Hợp đồng output port ({@code LoadAccountPort}...) KHÔNG khai báo checked exception nào —
 * application không nên phải biết "SQL" tồn tại. Adapter có trách nhiệm nuốt/đổi loại lỗi hạ tầng.</p>
 */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
