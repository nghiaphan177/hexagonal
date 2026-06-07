package com.acme.bank.domain;

/**
 * VALUE OBJECT: định danh tài khoản. Bọc {@code long} thay vì truyền long trần
 * ⇒ không lẫn với loại id khác, tự tài liệu hoá ý nghĩa tham số (type-safety).
 */
public record AccountId(long value) {

    /**
     * Tài khoản "THẾ GIỚI BÊN NGOÀI" (id = 0).
     *
     * <p>Quyết định mô hình hoá: tiền nạp/rút khỏi hệ thống cũng là một lần "chuyển khoản",
     * chỉ khác là đối tác là bên ngoài. Nhờ vậy MỌI dịch chuyển tiền đều đồng nhất dưới
     * dạng {@link Activity} (source → target), không cần ngoại lệ riêng cho nạp/rút mặt.</p>
     */
    public static final AccountId EXTERNAL = new AccountId(0L);

    public static AccountId of(long value) {
        return new AccountId(value);
    }
}
