package com.acme.bank.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * "CỬA SỔ HOẠT ĐỘNG": một lát cắt các {@link Activity} gần đây của tài khoản.
 *
 * <p>Vì sao không nạp TOÀN BỘ lịch sử? Một tài khoản có thể có hàng triệu bút toán.
 * Ta chỉ nạp một cửa sổ gần đây và cộng dồn phần còn lại vào {@code baselineBalance}
 * (xem {@link Account}). Đây là một quyết định thiết kế kinh điển khi aggregate "to dần".</p>
 */
public final class ActivityWindow {

    private final List<Activity> activities;

    public ActivityWindow(List<Activity> activities) {
        this.activities = new ArrayList<>(activities);
    }

    public ActivityWindow(Activity... activities) {
        this.activities = new ArrayList<>(Arrays.asList(activities));
    }

    /** Trả về bản sao bất biến — bảo vệ trạng thái nội bộ khỏi bị sửa từ bên ngoài. */
    public List<Activity> getActivities() {
        return List.copyOf(activities);
    }

    public void addActivity(Activity activity) {
        this.activities.add(activity);
    }

    /**
     * Số dư PHÁT SINH trong cửa sổ cho một tài khoản:
     * tổng tiền VÀO (target == accountId) trừ tổng tiền RA (source == accountId).
     */
    public Money calculateBalance(AccountId accountId) {
        Money depositBalance = activities.stream()
                .filter(a -> a.targetAccountId().equals(accountId))
                .map(Activity::money)
                .reduce(Money.ZERO, Money::plus);

        Money withdrawalBalance = activities.stream()
                .filter(a -> a.sourceAccountId().equals(accountId))
                .map(Activity::money)
                .reduce(Money.ZERO, Money::plus);

        return depositBalance.minus(withdrawalBalance);
    }

    public LocalDateTime getStartTimestamp() {
        return activities.stream().map(Activity::timestamp).min(LocalDateTime::compareTo).orElse(null);
    }

    public LocalDateTime getEndTimestamp() {
        return activities.stream().map(Activity::timestamp).max(LocalDateTime::compareTo).orElse(null);
    }
}
