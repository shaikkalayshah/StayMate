package com.staymate.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

/** One pool per web application. Closing a borrowed connection returns it to the pool. */
public final class DBConnection implements AutoCloseable {
    private final HikariDataSource pool;

    public DBConnection(String password, String port) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Missing STAYMATE_DB_PASSWORD");
        }
        int number = parsePort(port);
        HikariConfig config = new HikariConfig();
        config.setPoolName("StayMate");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl("jdbc:mysql://127.0.0.1:" + number + "/staymate_db"
                + "?sslMode=REQUIRED&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
                + "&connectTimeout=2500&socketTimeout=4000");
        config.setUsername("staymate_check");
        config.setPassword(password);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(4000);
        config.setValidationTimeout(1500);
        config.setInitializationFailTimeout(-1);
        pool = new HikariDataSource(config);
    }

    static int parsePort(String value) {
        if (value == null || value.isBlank()) return 3306;
        int port = Integer.parseInt(value.trim());
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid MySQL port");
        return port;
    }

    public Connection getConnection() throws SQLException {
        return pool.getConnection();
    }

    @Override public void close() {
        pool.close();
    }
}
