package com.acme.bank.adapter.out.persistence.jdbc;

import com.acme.bank.application.port.out.LoadAccountPort;
import com.acme.bank.application.port.out.UpdateAccountStatePort;
import com.acme.bank.domain.Account;
import com.acme.bank.domain.AccountId;
import com.acme.bank.domain.AccountNotFoundException;
import com.acme.bank.domain.Activity;
import com.acme.bank.domain.ActivityId;
import com.acme.bank.domain.ActivityWindow;
import com.acme.bank.domain.Money;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Bản cài đặt JDBC của {@link LoadAccountPort} và {@link UpdateAccountStatePort}.
 *
 * <p>Toàn bộ "MAPPING" giữa bảng quan hệ và mô hình miền nằm gọn ở đây. Lõi không bao giờ thấy
 * {@code ResultSet}, {@code Connection} hay câu SQL nào.</p>
 *
 * <p><b>Ghi chú về giao dịch:</b> mỗi {@code updateActivities} tự mở/đóng connection (auto-commit).
 * Khi {@code SendMoneyService} gọi hai lần (nguồn + đích), về lý thuyết cần GỘP vào MỘT giao dịch.
 * Xem {@code docs/05-...} và {@code docs/adr} để bàn cách giải quyết (Spring {@code @Transactional},
 * hoặc thêm một output port quản lý giao dịch). Ở dự án học, ta giữ đơn giản và nêu rõ giới hạn này.</p>
 */
public class JdbcAccountPersistenceAdapter implements LoadAccountPort, UpdateAccountStatePort {

    private final DataSource dataSource;

    public JdbcAccountPersistenceAdapter(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    @Override
    public Account loadAccount(AccountId accountId) {
        try (Connection c = dataSource.getConnection()) {
            long baseline = loadBaseline(c, accountId);
            List<Activity> activities = loadActivities(c, accountId);
            return Account.withId(accountId, Money.of(baseline), new ActivityWindow(activities));
        } catch (SQLException e) {
            throw new PersistenceException("Lỗi khi nạp tài khoản id=" + accountId.value(), e);
        }
    }

    private long loadBaseline(Connection c, AccountId accountId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT baseline_balance FROM account WHERE id = ?")) {
            ps.setLong(1, accountId.value());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new AccountNotFoundException(accountId);
                }
                return rs.getLong(1);
            }
        }
    }

    private List<Activity> loadActivities(Connection c, AccountId accountId) throws SQLException {
        List<Activity> activities = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, owner_account_id, source_account_id, target_account_id, ts, amount "
                        + "FROM activity WHERE owner_account_id = ? ORDER BY id")) {
            ps.setLong(1, accountId.value());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    activities.add(new Activity(
                            ActivityId.of(rs.getLong("id")),
                            AccountId.of(rs.getLong("owner_account_id")),
                            AccountId.of(rs.getLong("source_account_id")),
                            AccountId.of(rs.getLong("target_account_id")),
                            rs.getTimestamp("ts").toLocalDateTime(),
                            Money.of(rs.getLong("amount"))));
                }
            }
        }
        return activities;
    }

    @Override
    public void updateActivities(Account account) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO activity "
                             + "(owner_account_id, source_account_id, target_account_id, ts, amount) "
                             + "VALUES (?, ?, ?, ?, ?)")) {
            for (Activity activity : account.getActivityWindow().getActivities()) {
                if (activity.hasId()) {
                    continue; // chỉ ghi bút toán MỚI (id == null)
                }
                ps.setLong(1, activity.ownerAccountId().value());
                ps.setLong(2, activity.sourceAccountId().value());
                ps.setLong(3, activity.targetAccountId().value());
                ps.setTimestamp(4, Timestamp.valueOf(activity.timestamp()));
                ps.setLong(5, activity.money().amount().longValueExact());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenceException(
                    "Lỗi khi ghi hoạt động cho tài khoản id=" + account.getId().value(), e);
        }
    }
}
