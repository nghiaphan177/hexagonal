package com.acme.bank.adapter.out.persistence.jdbc;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.logging.Logger;

/**
 * {@link DataSource} tối giản tạo kết nối từ một JDBC URL qua {@link DriverManager}.
 *
 * <p>Mục đích: cả bootstrap lẫn test có thể tạo DataSource mà KHÔNG cần import class nào của H2 —
 * driver được nạp tự động qua ServiceLoader khi DriverManager thấy URL {@code jdbc:h2:...}. Trong
 * sản phẩm thật bạn sẽ thay bằng connection pool (HikariCP) — vẫn là cùng interface {@link DataSource}.</p>
 */
public final class JdbcUrlDataSource implements DataSource {

    private final String url;
    private final String user;
    private final String password;

    public JdbcUrlDataSource(String url) {
        this(url, "sa", ""); // mặc định của H2
    }

    public JdbcUrlDataSource(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public Connection getConnection(String username, String pwd) throws SQLException {
        return DriverManager.getConnection(url, username, pwd);
    }

    // ----- các phương thức còn lại của DataSource không cần cho dự án học -----
    @Override public PrintWriter getLogWriter() { return null; }
    @Override public void setLogWriter(PrintWriter out) { }
    @Override public void setLoginTimeout(int seconds) { }
    @Override public int getLoginTimeout() { return 0; }
    @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }
    @Override public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        throw new SQLException("Không phải wrapper cho " + iface);
    }
    @Override public boolean isWrapperFor(Class<?> iface) {
        return iface.isInstance(this);
    }
}
