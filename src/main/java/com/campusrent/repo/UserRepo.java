package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.CreditEvent;
import com.campusrent.model.User;
import com.campusrent.util.Dates;
import com.campusrent.util.Passwords;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public final class UserRepo {

    private UserRepo() {
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(
                Db.lng(rs, "id"),
                Db.str(rs, "username"),
                Db.str(rs, "real_name"),
                Db.str(rs, "student_no"),
                Db.str(rs, "role"),
                Db.intVal(rs, "credit_score"),
                Db.str(rs, "created_at"));
    }

    public static User findById(long id) {
        return Db.queryOne("SELECT * FROM users WHERE id = ?", UserRepo::map, id);
    }

    public static User findByUsername(String username) {
        return Db.queryOne("SELECT * FROM users WHERE username = ?", UserRepo::map, username);
    }

    public static boolean usernameExists(String username) {
        return Db.count("SELECT COUNT(*) FROM users WHERE username = ?", username) > 0;
    }

    public static boolean studentNoExists(String studentNo, long excludeUserId) {
        return Db.count("SELECT COUNT(*) FROM users WHERE student_no = ? AND id <> ?",
                studentNo, excludeUserId) > 0;
    }

    /** 注册学生账号：创建用户并初始化保证金账户。 */
    public static User registerStudent(String username, String rawPassword, String realName, String studentNo) {
        final String password = Passwords.hash(rawPassword);
        final String now = Dates.now();
        long id = Db.inTx(conn -> {
            long uid = 0L;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                            + "VALUES(?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, username);
                ps.setString(2, password);
                ps.setString(3, realName);
                ps.setString(4, studentNo);
                ps.setString(5, "STUDENT");
                ps.setInt(6, 80);
                ps.setString(7, now);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        uid = keys.getLong(1);
                    }
                }
            }
            if (uid <= 0L) {
                throw new IllegalStateException("创建用户失败");
            }
            DepositRepo.ensure(conn, uid);
            return uid;
        });
        return findById(id);
    }

    public static void updateProfile(long userId, String realName, String studentNo) {
        Db.update("UPDATE users SET real_name = ?, student_no = ? WHERE id = ?", realName, studentNo, userId);
    }

    public static void updatePassword(long userId, String rawPassword) {
        Db.update("UPDATE users SET password = ? WHERE id = ?", Passwords.hash(rawPassword), userId);
    }

    public static User authenticate(String username, String rawPassword) {
        return Db.queryOne("SELECT * FROM users WHERE username = ?", rs -> {
            if (!Passwords.matches(rawPassword, rs.getString("password"))) {
                return null;
            }
            return map(rs);
        }, username);
    }

    public static List<User> listStudents() {
        return Db.query("SELECT * FROM users WHERE role = 'STUDENT' ORDER BY credit_score DESC", UserRepo::map);
    }

    public static List<java.util.Map<String, Object>> listWithStats() {
        return Db.query("SELECT u.id, u.username, u.real_name, u.student_no, u.credit_score, u.created_at, "
                + "COALESCE(a.available_cents,0) AS available_cents, "
                + "COALESCE(a.frozen_cents,0) AS frozen_cents, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.renter_id = u.id) AS rent_count, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.owner_id = u.id) AS lend_count, "
                + "(SELECT COUNT(*) FROM orders o WHERE (o.renter_id = u.id OR o.owner_id = u.id) "
                + "AND o.status NOT IN ('COMPLETED','CANCELLED')) AS active_count, "
                + "(SELECT COUNT(*) FROM credit_events e WHERE e.user_id = u.id) AS event_count "
                + "FROM users u LEFT JOIN deposit_accounts a ON a.user_id = u.id "
                + "WHERE u.role = 'STUDENT' ORDER BY u.credit_score DESC, u.id", rs -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("id", Db.lng(rs, "id"));
            m.put("username", Db.str(rs, "username"));
            m.put("realName", Db.str(rs, "real_name"));
            m.put("studentNo", Db.str(rs, "student_no"));
            m.put("creditScore", Db.intVal(rs, "credit_score"));
            m.put("level", com.campusrent.util.Dicts.creditLevel(Db.intVal(rs, "credit_score")));
            m.put("levelCss", com.campusrent.util.Dicts.creditLevelCss(Db.intVal(rs, "credit_score")));
            m.put("initial", String.valueOf(com.campusrent.util.Pinyin.firstLetter(Db.str(rs, "real_name"))));
            m.put("createdAt", Db.str(rs, "created_at"));
            String created = Db.str(rs, "created_at");
            m.put("createdDate", created.length() > 10 ? created.substring(0, 10) : created);
            m.put("availableText", com.campusrent.util.Dicts.yuan(Db.intVal(rs, "available_cents")));
            m.put("frozenText", com.campusrent.util.Dicts.yuan(Db.intVal(rs, "frozen_cents")));
            m.put("rentCount", Db.intVal(rs, "rent_count"));
            m.put("lendCount", Db.intVal(rs, "lend_count"));
            m.put("activeCount", Db.intVal(rs, "active_count"));
            m.put("eventCount", Db.intVal(rs, "event_count"));
            return m;
        });
    }

    public static List<CreditEvent> creditEvents(long userId) {
        return Db.query("SELECT * FROM credit_events WHERE user_id = ? ORDER BY id DESC", rs -> new CreditEvent(
                Db.lng(rs, "id"),
                Db.intVal(rs, "delta"),
                Db.str(rs, "reason"),
                rs.getObject("ref_order_id") == null ? null : Db.lng(rs, "ref_order_id"),
                Db.str(rs, "created_at")), userId);
    }

    public static void changeCredit(Connection conn, long userId, int delta, String reason, Long refOrderId)
            throws SQLException {
        int current = 100;
        try (PreparedStatement ps = conn.prepareStatement("SELECT credit_score FROM users WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    current = rs.getInt(1);
                }
            }
        }
        int next = Math.max(0, Math.min(100, current + delta));
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET credit_score = ? WHERE id = ?")) {
            ps.setInt(1, next);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO credit_events(user_id, delta, reason, ref_order_id, created_at) VALUES(?,?,?,?,?)")) {
            ps.setLong(1, userId);
            ps.setInt(2, next - current);
            ps.setString(3, reason);
            if (refOrderId == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setLong(4, refOrderId);
            }
            ps.setString(5, Dates.now());
            ps.executeUpdate();
        }
    }

    public static Long nullableLong(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }
}
