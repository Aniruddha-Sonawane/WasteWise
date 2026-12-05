package com.wastewise.util;

import java.sql.Connection;
import java.sql.SQLException;
import org.apache.tomcat.dbcp.dbcp2.BasicDataSource;

/** Connection pool (Tomcat's bundled DBCP2). Configure with DB_URL, DB_USER, DB_PASSWORD, DB_DRIVER. */
public final class DB {
    private static volatile BasicDataSource ds;
    private DB() {}

    public static synchronized void init() {
        if (ds != null) return;
        BasicDataSource b = new BasicDataSource();
        b.setDriverClassLoader(DB.class.getClassLoader());
        b.setDriverClassName(Config.get("DB_DRIVER", "com.mysql.cj.jdbc.Driver"));
        b.setUrl(Config.get("DB_URL",
                "jdbc:mysql://localhost:3306/wastewise?useSSL=false&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true"));
        b.setUsername(Config.get("DB_USER", "root"));
        b.setPassword(Config.get("DB_PASSWORD", ""));
        b.setInitialSize(2);
        b.setMaxTotal(Integer.parseInt(Config.get("DB_POOL_MAX", "25")));
        b.setMaxIdle(10);
        b.setMaxWaitMillis(8000);
        b.setValidationQuery("SELECT 1");
        b.setTestOnBorrow(true);
        ds = b;
    }

    public static Connection get() throws SQLException {
        if (ds == null) init();
        return ds.getConnection();
    }

    public static synchronized void close() {
        if (ds != null) {
            try { ds.close(); } catch (SQLException ignored) { }
            ds = null;
        }
    }
}
