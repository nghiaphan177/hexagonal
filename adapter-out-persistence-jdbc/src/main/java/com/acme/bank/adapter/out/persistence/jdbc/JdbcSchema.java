package com.acme.bank.adapter.out.persistence.jdbc;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/** Tạo schema + nạp tài khoản mẫu cho bản JDBC. (Trong thực tế thường dùng Flyway/Liquibase.) */
public final class JdbcSchema {

    private JdbcSchema() { }

    public static void initialize(DataSource dataSource) {
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                    CREATE TABLE IF NOT EXISTS account (
                        id               BIGINT PRIMARY KEY,
                        baseline_balance BIGINT NOT NULL
                    )""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS activity (
                        id                BIGINT AUTO_INCREMENT PRIMARY KEY,
                        owner_account_id  BIGINT NOT NULL,
                        source_account_id BIGINT NOT NULL,
                        target_account_id BIGINT NOT NULL,
                        ts                TIMESTAMP NOT NULL,
                        amount            BIGINT NOT NULL
                    )""");
        } catch (SQLException e) {
            throw new PersistenceException("Không khởi tạo được schema", e);
        }
    }

    public static void seedAccount(DataSource dataSource, long id, long baselineBalance) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "MERGE INTO account (id, baseline_balance) VALUES (?, ?)")) {
            ps.setLong(1, id);
            ps.setLong(2, baselineBalance);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Không nạp được tài khoản mẫu id=" + id, e);
        }
    }
}
