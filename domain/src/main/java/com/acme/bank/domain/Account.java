package com.acme.bank.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * AGGREGATE ROOT — người gác cổng các BẤT BIẾN nghiệp vụ của một tài khoản.
 *
 * <p>Bất biến được bảo vệ ở đây: <b>không cho phép rút quá số dư</b> (no overdraft).
 * Mọi thay đổi trạng thái phải đi qua phương thức nghiệp vụ ({@link #withdraw}, {@link #deposit}),
 * KHÔNG có setter public. Đây là "rich domain model" — đối lập với "anemic model"
 * (túi getter/setter, logic nằm ở service). Logic nằm CÙNG dữ liệu nó bảo vệ.</p>
 *
 * <p>Số dư = {@code baselineBalance} (đã chốt trước cửa sổ) + số dư phát sinh trong
 * {@link ActivityWindow}. Cách này cho phép không phải nạp toàn bộ lịch sử khổng lồ.</p>
 */
public final class Account {

    private final AccountId id;            // null nếu tài khoản chưa từng được persist
    private final Money baselineBalance;   // số dư đã chốt TRƯỚC cửa sổ hoạt động
    private final ActivityWindow activityWindow;

    private Account(AccountId id, Money baselineBalance, ActivityWindow activityWindow) {
        this.id = id;
        this.baselineBalance = Objects.requireNonNull(baselineBalance, "baselineBalance");
        this.activityWindow = Objects.requireNonNull(activityWindow, "activityWindow");
    }

    public static Account withId(AccountId id, Money baselineBalance, ActivityWindow window) {
        return new Account(Objects.requireNonNull(id, "id"), baselineBalance, window);
    }

    public static Account withoutId(Money baselineBalance, ActivityWindow window) {
        return new Account(null, baselineBalance, window);
    }

    public AccountId getId() {
        return id;
    }

    public Money getBaselineBalance() {
        return baselineBalance;
    }

    public ActivityWindow getActivityWindow() {
        return activityWindow;
    }

    public Money calculateBalance() {
        return baselineBalance.plus(activityWindow.calculateBalance(this.id));
    }

    /**
     * Rút {@code money} để chuyển tới {@code targetAccountId}.
     *
     * <p>Trả về {@code false} nếu KHÔNG đủ số dư. Lưu ý quyết định thiết kế: "không đủ tiền"
     * là một <b>kết quả nghiệp vụ bình thường</b> (người dùng vẫn nhập đúng), nên dùng giá trị
     * trả về — KHÔNG ném exception. Exception để dành cho cái thực sự bất thường (xem
     * {@link ThresholdExceededException} ở tầng application).</p>
     */
    public boolean withdraw(Money money, AccountId targetAccountId, LocalDateTime when) {
        if (!mayWithdraw(money)) {
            return false;
        }
        this.activityWindow.addActivity(
                Activity.newActivity(this.id, this.id, targetAccountId, when, money));
        return true;
    }

    private boolean mayWithdraw(Money money) {
        return calculateBalance().minus(money).isPositiveOrZero();
    }

    /**
     * Nạp {@code money} vào tài khoản này từ {@code sourceAccountId}.
     * Luôn thành công: thêm tiền không vi phạm bất biến nào.
     */
    public boolean deposit(Money money, AccountId sourceAccountId, LocalDateTime when) {
        this.activityWindow.addActivity(
                Activity.newActivity(this.id, sourceAccountId, this.id, when, money));
        return true;
    }
}
