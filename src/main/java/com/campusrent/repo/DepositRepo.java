package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.DepositAccount;
import com.campusrent.model.DepositEntry;
import com.campusrent.service.BookingService;
import com.campusrent.util.Dates;
import com.campusrent.util.Dicts;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class DepositRepo {

    private DepositRepo() {
    }

    public static DepositAccount find(long userId) {
        return Db.queryOne("SELECT * FROM deposit_accounts WHERE user_id = ?", rs -> new DepositAccount(
                Db.lng(rs, "user_id"),
                Db.intVal(rs, "available_cents"),
                Db.intVal(rs, "frozen_cents"),
                Db.intVal(rs, "credit_used_cents"),
                Db.intVal(rs, "total_in_cents"),
                Db.intVal(rs, "total_out_cents")), userId);
    }

    public static void useCredit(Connection conn, long userId, int amount) throws SQLException {
        if (amount <= 0) {
            return;
        }
        ensure(conn, userId);
        exec(conn, "UPDATE deposit_accounts SET credit_used_cents = credit_used_cents + ?, updated_at = ? "
                + "WHERE user_id = ?", amount, Dates.now(), userId);
    }

    public static void releaseCredit(Connection conn, long userId, int amount) throws SQLException {
        if (amount <= 0) {
            return;
        }
        exec(conn, "UPDATE deposit_accounts SET credit_used_cents = "
                + "CASE WHEN credit_used_cents >= ? THEN credit_used_cents - ? ELSE 0 END, updated_at = ? "
                + "WHERE user_id = ?", amount, amount, Dates.now(), userId);
    }

    public static void ensure(Connection conn, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO deposit_accounts(user_id, available_cents, frozen_cents, total_in_cents, "
              + "total_out_cents, updated_at) SELECT ?,0,0,0,0,? WHERE NOT EXISTS "
              + "(SELECT 1 FROM deposit_accounts WHERE user_id = ?)")) {
            ps.setLong(1, userId);
            ps.setString(2, Dates.now());
            ps.setLong(3, userId);
            ps.executeUpdate();
        }
    }

    public static List<DepositEntry> txnsOfUser(long userId, int limit) {
        return Db.query("SELECT * FROM deposit_txns WHERE user_id = ? ORDER BY id DESC LIMIT ?",
                DepositRepo::map, userId, limit);
    }

    public static List<DepositEntry> txnsOfOrder(long orderId) {
        return Db.query("SELECT * FROM deposit_txns WHERE order_id = ? ORDER BY id", DepositRepo::map, orderId);
    }

    public static List<DepositEntry> allTxns(int limit) {
        return Db.query("SELECT * FROM deposit_txns ORDER BY id DESC LIMIT ?", DepositRepo::map, limit);
    }

    public static List<Object[]> accountsSummary() {
        return Db.query("SELECT u.real_name, u.username, a.available_cents, a.frozen_cents, "
                + "a.total_in_cents, a.total_out_cents FROM deposit_accounts a "
                + "JOIN users u ON u.id = a.user_id ORDER BY a.frozen_cents DESC, u.id",
                rs -> new Object[]{
                        Db.str(rs, "real_name"),
                        Db.str(rs, "username"),
                        Db.intVal(rs, "available_cents"),
                        Db.intVal(rs, "frozen_cents"),
                        Db.intVal(rs, "total_in_cents"),
                        Db.intVal(rs, "total_out_cents")
                });
    }

    public static String userNameOf(long userId) {
        String name = Db.queryOne("SELECT real_name FROM users WHERE id = ?",
                rs -> Db.str(rs, "real_name"), userId);
        return name == null ? ("#" + userId) : name;
    }

    private static DepositEntry map(ResultSet rs) throws SQLException {
        long orderId = rs.getLong("order_id");

        boolean orderNull = rs.wasNull();
        return new DepositEntry(
                Db.lng(rs, "id"),
                Db.lng(rs, "user_id"),
                Db.str(rs, "type"),
                Db.intVal(rs, "amount_cents"),
                orderNull ? null : orderId,
                Db.str(rs, "note"),
                Db.str(rs, "created_at"));
    }

    public static void deposit(Connection conn, long userId, int amount, String method, String txn)
            throws SQLException {
        ensure(conn, userId);
        String txnNo = txn == null ? "" : txn.trim();
        if (!txnNo.isEmpty() && countTxnNo(conn, txnNo) > 0) {
            throw new BookingService.BizException("该支付单号已入账，请勿重复提交");
        }
        exec(conn, "UPDATE deposit_accounts SET available_cents = available_cents + ?, "
                + "total_in_cents = total_in_cents + ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "DEPOSIT", amount, null, txnNo.isEmpty() ? null : txnNo,
                "充值（" + Dicts.payMethodText(method) + (txnNo.isEmpty() ? "" : "，单号 " + txnNo) + "）");
    }

    private static int countTxnNo(Connection conn, String txnNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM deposit_txns WHERE txn_no = ?")) {
            ps.setString(1, txnNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public static void compensate(Connection conn, long userId, long orderId, int amount, String note)
            throws SQLException {
        if (amount <= 0) {
            return;
        }
        ensure(conn, userId);
        exec(conn, "UPDATE deposit_accounts SET available_cents = available_cents + ?, "
                + "total_in_cents = total_in_cents + ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "COMPENSATE", amount, orderId, null, note);
    }

    public static void withdraw(Connection conn, long userId, int amount, String method)
            throws SQLException {
        ensure(conn, userId);
        int before = available(conn, userId);
        if (before < amount) {
            throw new BookingService.BizException("可用余额不足，当前可提 " + Dicts.yuan(before));
        }
        exec(conn, "UPDATE deposit_accounts SET available_cents = available_cents - ?, "
                + "total_out_cents = total_out_cents + ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "WITHDRAW", amount, null, null, "提现到" + Dicts.payMethodText(method));
    }

    public static void hold(Connection conn, long userId, long orderId, int amount, String note)
            throws SQLException {
        ensure(conn, userId);
        int before = available(conn, userId);
        if (before < amount) {
            throw new BookingService.BizException(
                    "保证金余额不足：本单需冻结 " + Dicts.yuan(amount) + "，当前可用 " + Dicts.yuan(before)
                    + "，还差 " + Dicts.yuan(amount - before) + "，请先充值");
        }
        exec(conn, "UPDATE deposit_accounts SET available_cents = available_cents - ?, "
                + "frozen_cents = frozen_cents + ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "HOLD", amount, orderId, null, note);
    }

    public static void unfreeze(Connection conn, long userId, long orderId, int amount, String note)
            throws SQLException {
        if (amount <= 0) {
            return;
        }
        exec(conn, "UPDATE deposit_accounts SET available_cents = available_cents + ?, "
                + "frozen_cents = frozen_cents - ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "UNFREEZE", amount, orderId, null, note);
    }

    public static void deduct(Connection conn, long userId, long orderId, int amount, String note)
            throws SQLException {
        if (amount <= 0) {
            return;
        }
        exec(conn, "UPDATE deposit_accounts SET frozen_cents = frozen_cents - ?, "
                + "total_out_cents = total_out_cents + ?, updated_at = ? WHERE user_id = ?",
                amount, amount, Dates.now(), userId);
        txn(conn, userId, "DEDUCT", amount, orderId, null, note);
    }

    private static int available(Connection conn, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT available_cents FROM deposit_accounts WHERE user_id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static void txn(Connection conn, long userId, String type, int amount,
                            Long orderId, String txnNo, String note) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO deposit_txns(user_id, type, amount_cents, order_id, txn_no, note, created_at) "
              + "VALUES(?,?,?,?,?,?,?)")) {
            ps.setLong(1, userId);
            ps.setString(2, type);
            ps.setInt(3, amount);
            if (orderId == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setLong(4, orderId);
            }
            if (txnNo == null) {
                ps.setNull(5, java.sql.Types.VARCHAR);
            } else {
                ps.setString(5, txnNo);
            }
            ps.setString(6, note);
            ps.setString(7, Dates.now());
            ps.executeUpdate();
        }
    }

    private static void exec(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
