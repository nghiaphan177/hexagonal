package com.acme.bank.application.port.in;

/**
 * INPUT PORT: chuyển tiền giữa hai tài khoản.
 *
 * <p>Đây là "hợp đồng" mà thế giới bên ngoài thấy được. Giao diện cố tình HẸP: một use case,
 * một phương thức. Trả về {@code true/false} cho kết quả nghiệp vụ bình thường (đủ/không đủ tiền);
 * ném {@link com.acme.bank.domain.ThresholdExceededException} khi vi phạm chính sách.</p>
 */
public interface SendMoneyUseCase {

    /**
     * @return {@code true} nếu chuyển thành công; {@code false} nếu nguồn không đủ số dư.
     * @throws com.acme.bank.domain.ThresholdExceededException nếu vượt ngưỡng cho phép.
     * @throws com.acme.bank.domain.AccountNotFoundException nếu tài khoản không tồn tại.
     */
    boolean sendMoney(SendMoneyCommand command);
}
