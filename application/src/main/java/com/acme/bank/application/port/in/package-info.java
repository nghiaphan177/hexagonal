/**
 * INPUT PORTS (phía DRIVING / primary) — trả lời câu hỏi "ứng dụng LÀM ĐƯỢC gì".
 *
 * <p>Mỗi use case là một <b>interface hẹp</b> đi kèm một <b>command tự kiểm tra hợp lệ</b>
 * (self-validating command). Driving adapter (REST, CLI, test, lịch chạy...) gọi VÀO các
 * interface này. Adapter phụ thuộc port; port hoàn toàn không biết adapter nào tồn tại.</p>
 *
 * <p>Phân tách Command vs Query (CQRS nhẹ): {@link com.acme.bank.application.port.in.SendMoneyUseCase}
 * và {@link com.acme.bank.application.port.in.DepositUseCase} là lệnh (thay đổi trạng thái);
 * {@link com.acme.bank.application.port.in.GetAccountBalanceQuery} là truy vấn (chỉ đọc).</p>
 */
package com.acme.bank.application.port.in;
