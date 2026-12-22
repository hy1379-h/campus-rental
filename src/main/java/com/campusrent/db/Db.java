package com.campusrent.db;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Db {

    private static final Logger LOGGER = Logger.getLogger(Db.class.getName());
    private static final Object INIT_LOCK = new Object();

    private static volatile boolean initialized = false;
    private static String type = "sqlite";
    private static String driver = "org.sqlite.JDBC";
    private static String url = "jdbc:sqlite:data/campus-rental.db";
    private static String username = "";
    private static String password = "";
    private static boolean autoInit = true;
    private static boolean seed = true;

    private Db() {
    }

    public static void initialize() {
        synchronized (INIT_LOCK) {
            if (initialized) {
                return;
            }
            loadConfig();
            try {
                Class.forName(driver);
                if ("sqlite".equals(type)) {
                    ensureSqliteDirectory();
                }
                try (Connection conn = openConnection()) {
                    configure(conn);
                    if (autoInit) {
                        migrate(conn);
                        runScript(conn);
                    }
                }
                initialized = true;
                if (seed) {
                    Seeder.seedIfEmpty();
                }
                LOGGER.info("数据库就绪: " + type + " " + url);
            } catch (Exception ex) {
                throw new IllegalStateException("数据库初始化失败: " + ex.getMessage(), ex);
            }
        }
    }

    private static void loadConfig() {
        Properties p = new Properties();
        try (InputStream in = Db.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "读取 db.properties 失败，使用默认配置", ex);
        }
        type = prop("campus.db.type", p.getProperty("db.type", "sqlite"));
        driver = prop("campus.db.driver", p.getProperty("db.driver", "org.sqlite.JDBC"));
        url = prop("campus.db.url", p.getProperty("db.url", "jdbc:sqlite:data/campus-rental.db"));
        username = prop("campus.db.username", p.getProperty("db.username", ""));
        password = prop("campus.db.password", p.getProperty("db.password", ""));
        autoInit = Boolean.parseBoolean(prop("campus.db.autoInit", p.getProperty("db.autoInit", "true")));
        seed = Boolean.parseBoolean(prop("campus.db.seed", p.getProperty("db.seed", "true")));
        if (url.startsWith("jdbc:mysql")) {
            type = "mysql";
            if (driver == null || driver.trim().isEmpty()) {
                driver = "com.mysql.cj.jdbc.Driver";
            }
        }
    }

    private static String prop(String key, String fallback) {
        String v = System.getProperty(key);
        return v == null ? fallback : v;
    }

    private static void ensureSqliteDirectory() {
        String path = url.substring("jdbc:sqlite:".length());
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        if (path.isEmpty() || ":memory:".equals(path)) {
            return;
        }
        File parent = new File(path).getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    private static Connection openConnection() throws SQLException {
        if (username == null || username.isEmpty()) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, username, password);
    }

    private static void configure(Connection conn) throws SQLException {
        if ("sqlite".equals(type)) {
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");

                st.execute("PRAGMA busy_timeout = 8000");
            }
        }
    }

    private static void runScript(Connection conn) throws Exception {
        String resource = "/db/schema-" + type + ".sql";
        InputStream in = Db.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IllegalStateException("找不到建表脚本: " + resource);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {

                String trimmed = line.trim();
                if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                    continue;
                }
                sb.append(line).append('\n');
            }
        }
        try (Statement st = conn.createStatement()) {
            for (String sql : sb.toString().split(";")) {
                if (!sql.trim().isEmpty()) {
                    st.execute(sql);
                }
            }
        }
    }

    private static void migrate(Connection conn) {
        boolean sqlite = "sqlite".equals(type);
        quietly(conn, sqlite
                ? "ALTER TABLE items ADD COLUMN flaws_note TEXT"
                : "ALTER TABLE items ADD COLUMN flaws_note TEXT DEFAULT NULL");
        quietly(conn, "ALTER TABLE items ADD COLUMN purchase_cents INTEGER NOT NULL DEFAULT 0");
        quietly(conn, "ALTER TABLE items ADD COLUMN purchased_at TEXT");
        quietly(conn, "ALTER TABLE items ADD COLUMN maintain_cents INTEGER NOT NULL DEFAULT 0");
        quietly(conn, sqlite
                ? "ALTER TABLE items ADD COLUMN model3d_status TEXT NOT NULL DEFAULT 'NONE'"
                : "ALTER TABLE items ADD COLUMN model3d_status VARCHAR(20) NOT NULL DEFAULT 'NONE'");
        quietly(conn, sqlite
                ? "ALTER TABLE items ADD COLUMN model3d_file TEXT"
                : "ALTER TABLE items ADD COLUMN model3d_file VARCHAR(120) DEFAULT NULL");
        quietly(conn, sqlite
                ? "ALTER TABLE deposit_txns ADD COLUMN txn_no TEXT"
                : "ALTER TABLE deposit_txns ADD COLUMN txn_no VARCHAR(64) DEFAULT NULL");
        quietly(conn, sqlite
                ? "CREATE UNIQUE INDEX IF NOT EXISTS idx_deposit_txns_txn ON deposit_txns(txn_no)"
                : "CREATE UNIQUE INDEX idx_deposit_txns_txn ON deposit_txns(txn_no)");
    }

    private static void quietly(Connection conn, String sql) {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException ignore) {
        }
    }

    public static Connection getConnection() {
        initialize();
        try {
            Connection conn = openConnection();
            configure(conn);
            return conn;
        } catch (SQLException ex) {
            throw new IllegalStateException("获取数据库连接失败: " + ex.getMessage(), ex);
        }
    }

    public interface TxBody<T> {
        T run(Connection conn) throws Exception;
    }

    public static <T> T inTx(TxBody<T> body) {
        try (Connection conn = getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = body.run(conn);
                conn.commit();
                return result;
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignore) {

                }
                if (ex instanceof RuntimeException) {
                    throw (RuntimeException) ex;
                }
                throw new IllegalStateException(ex.getMessage(), ex);
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("事务执行失败: " + ex.getMessage(), ex);
        }
    }

    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> list = new ArrayList<T>();
                while (rs.next()) {
                    list.add(mapper.map(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("查询失败: " + ex.getMessage(), ex);
        }
    }

    public static <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = query(sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    public static long count(String sql, Object... params) {
        Long v = queryOne(sql, new RowMapper<Long>() {
            @Override
            public Long map(ResultSet rs) throws SQLException {
                return rs.getLong(1);
            }
        }, params);
        return v == null ? 0L : v;
    }

    public static long sum(String sql, Object... params) {
        return count(sql, params);
    }

    public static int update(String sql, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("更新失败: " + ex.getMessage(), ex);
        }
    }

    public static long insert(String sql, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            return 0L;
        } catch (SQLException ex) {
            throw new IllegalStateException("写入失败: " + ex.getMessage(), ex);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    public static String str(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return v == null ? "" : v;
    }

    public static String str(ResultSet rs, String col, String fallback) throws SQLException {
        String v = rs.getString(col);
        return v == null ? fallback : v;
    }

    public static long lng(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? 0L : v;
    }

    public static int intVal(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? 0 : v;
    }

    public static String getType() {
        return type;
    }

    public static String getUrl() {
        return url;
    }

    public static boolean isSqlite() {
        return "sqlite".equals(type);
    }
}
