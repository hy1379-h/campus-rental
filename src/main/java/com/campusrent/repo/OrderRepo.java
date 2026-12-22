package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.Claim;
import com.campusrent.model.Debt;
import com.campusrent.model.DepositEntry;
import com.campusrent.model.Dispute;
import com.campusrent.model.Order;
import com.campusrent.model.StatusLog;
import com.campusrent.util.Dates;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OrderRepo {

    private OrderRepo() {
    }

    private static final String BASE_SELECT =
            "SELECT o.*, i.title AS item_title, i.cover_emoji, i.cover_color, i.category AS item_category, "
          + "uo.real_name AS owner_name, ur.real_name AS renter_name, "
          + "ur.student_no AS renter_no, ur.credit_score AS renter_credit, "
          + "(SELECT p.id FROM item_photos p WHERE p.item_id = i.id ORDER BY p.sort_no, p.id LIMIT 1) AS cover_photo_id "
          + "FROM orders o "
          + "JOIN items i ON i.id = o.item_id "
          + "JOIN users uo ON uo.id = o.owner_id "
          + "JOIN users ur ON ur.id = o.renter_id ";

    private static Order map(ResultSet rs) throws SQLException {
        Order o = new Order(
                Db.lng(rs, "id"),
                Db.str(rs, "order_no"),
                Db.lng(rs, "item_id"),
                Db.lng(rs, "renter_id"),
                Db.lng(rs, "owner_id"),
                Dates.parse(Db.str(rs, "start_date")),
                Dates.parse(Db.str(rs, "end_date")),
                Db.intVal(rs, "days"),
                Db.intVal(rs, "rent_cents"),
                Db.intVal(rs, "deposit_cents"),
                Db.intVal(rs, "deposit_frozen"),
                Db.str(rs, "deposit_status"),
                Db.str(rs, "status"),
                Db.str(rs, "handover_json"),
                Dates.parseDateTime(Db.str(rs, "created_at")));
        try {
            o.setItemTitle(Db.str(rs, "item_title"));
            o.setItemEmoji(Db.str(rs, "cover_emoji", "📦"));
            o.setItemColor(Db.str(rs, "cover_color", "#5b5bd6"));
            long coverPhotoId = Db.lng(rs, "cover_photo_id");
            o.setItemCoverPhotoId(rs.wasNull() ? 0 : coverPhotoId);
            o.setItemCategory(Db.str(rs, "item_category"));
            o.setOwnerName(Db.str(rs, "owner_name"));
            o.setRenterName(Db.str(rs, "renter_name"));
            o.setRenterStudentNo(Db.str(rs, "renter_no"));
            o.setRenterCredit(Db.intVal(rs, "renter_credit"));
            o.setPaidAt(Db.str(rs, "paid_at"));
            o.setPayMethod(Db.str(rs, "pay_method"));
            o.setPayTxn(Db.str(rs, "pay_txn"));
            o.setCreditUsedCents(Db.intVal(rs, "credit_used_cents"));
        } catch (SQLException ignore) {

        }
        return o;
    }

    public static Order findById(long id) {
        return Db.queryOne(BASE_SELECT + "WHERE o.id = ?", OrderRepo::map, id);
    }

    public static int spentOnItem(long userId, long itemId) {
        return (int) Db.count("SELECT COALESCE(SUM(rent_cents),0) FROM orders "
                + "WHERE renter_id = ? AND item_id = ? AND status = 'COMPLETED'", userId, itemId);
    }
    public static java.util.Map<String, Object> incomeStats(long itemId) {
        return Db.queryOne("SELECT COALESCE(SUM(rent_cents),0) AS income, COALESCE(SUM(days),0) AS days, "
                + "COUNT(*) AS cnt FROM orders WHERE item_id = ? AND status = 'COMPLETED'", rs -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
            m.put("income", Db.intVal(rs, "income"));
            m.put("days", Db.intVal(rs, "days"));
            m.put("count", Db.intVal(rs, "cnt"));
            return m;
        }, itemId);
    }
    public static List<Order> listByRenter(long renterId) {
        return Db.query(BASE_SELECT + "WHERE o.renter_id = ? ORDER BY o.id DESC", OrderRepo::map, renterId);
    }

    public static List<Order> listByOwner(long ownerId) {
        return Db.query(BASE_SELECT + "WHERE o.owner_id = ? ORDER BY o.id DESC", OrderRepo::map, ownerId);
    }

    public static List<Order> listAll(int limit) {
        return Db.query(BASE_SELECT + "ORDER BY o.id DESC LIMIT ?", OrderRepo::map, limit);
    }

    public static List<Order> listByStatus(String status, int limit) {
        return Db.query(BASE_SELECT + "WHERE o.status = ? ORDER BY o.id DESC LIMIT ?",
                OrderRepo::map, status, limit);
    }

    public static List<StatusLog> logs(long orderId) {
        return Db.query("SELECT l.*, u.real_name AS actor_name FROM order_logs l "
                + "LEFT JOIN users u ON u.id = l.actor_id WHERE l.order_id = ? ORDER BY l.id", rs -> new StatusLog(
                Db.lng(rs, "id"),
                Db.str(rs, "from_status"),
                Db.str(rs, "to_status"),
                Db.str(rs, "actor_name", "系统"),
                Db.str(rs, "note"),
                Db.str(rs, "created_at")), orderId);
    }

    public static List<DepositEntry> deposits(long orderId) {
        return com.campusrent.repo.DepositRepo.txnsOfOrder(orderId);
    }

    public static int depositBalance(long orderId) {
        long hold = Db.count("SELECT COALESCE(SUM(amount_cents),0) FROM deposit_txns "
                + "WHERE order_id = ? AND type = 'HOLD'", orderId);
        long out = Db.count("SELECT COALESCE(SUM(amount_cents),0) FROM deposit_txns "
                + "WHERE order_id = ? AND type IN ('UNFREEZE','DEDUCT')", orderId);
        return (int) (hold - out);
    }

    private static Claim mapClaim(ResultSet rs) throws SQLException {
        Claim c = new Claim(
                Db.lng(rs, "id"),
                Db.lng(rs, "order_id"),
                Db.lng(rs, "claimant_id"),
                Db.str(rs, "type", "DAMAGE"),
                Db.str(rs, "reason"),
                Db.intVal(rs, "amount_cents"),
                Db.intVal(rs, "recovered_cents"),
                Db.str(rs, "status"),
                Db.str(rs, "resolution"),
                Db.str(rs, "created_at"));
        try {
            c.setOrderNo(Db.str(rs, "order_no"));
            c.setItemTitle(Db.str(rs, "item_title"));
            c.setClaimantName(Db.str(rs, "claimant_name"));
        } catch (SQLException ignore) {

        }
        return c;
    }

    private static final String CLAIM_SELECT =
            "SELECT c.*, o.order_no, i.title AS item_title, u.real_name AS claimant_name "
          + "FROM claims c JOIN orders o ON o.id = c.order_id "
          + "JOIN items i ON i.id = o.item_id JOIN users u ON u.id = c.claimant_id ";

    public static List<Claim> claimsByOrder(long orderId) {
        return Db.query(CLAIM_SELECT + "WHERE c.order_id = ? ORDER BY c.id DESC", OrderRepo::mapClaim, orderId);
    }

    public static List<Claim> listClaims(String status) {
        if (status == null || status.isEmpty()) {
            return Db.query(CLAIM_SELECT + "ORDER BY c.id DESC", OrderRepo::mapClaim);
        }
        return Db.query(CLAIM_SELECT + "WHERE c.status = ? ORDER BY c.id DESC", OrderRepo::mapClaim, status);
    }

    public static Claim findClaim(long id) {
        return Db.queryOne(CLAIM_SELECT + "WHERE c.id = ?", OrderRepo::mapClaim, id);
    }

    private static Dispute mapDispute(ResultSet rs) throws SQLException {
        Dispute d = new Dispute(
                Db.lng(rs, "id"),
                Db.lng(rs, "order_id"),
                Db.lng(rs, "renter_id"),
                Db.str(rs, "reason"),
                Db.str(rs, "evidence"),
                Db.str(rs, "status"),
                Db.str(rs, "resolution"),
                Db.str(rs, "created_at"));
        try {
            d.setOrderNo(Db.str(rs, "order_no"));
            d.setItemTitle(Db.str(rs, "item_title"));
            d.setRenterName(Db.str(rs, "renter_name"));
        } catch (SQLException ignore) {

        }
        return d;
    }

    private static final String DISPUTE_SELECT =
            "SELECT d.*, o.order_no, i.title AS item_title, u.real_name AS renter_name "
          + "FROM disputes d JOIN orders o ON o.id = d.order_id "
          + "JOIN items i ON i.id = o.item_id JOIN users u ON u.id = d.renter_id ";

    public static List<Dispute> disputesByOrder(long orderId) {
        return Db.query(DISPUTE_SELECT + "WHERE d.order_id = ? ORDER BY d.id DESC",
                OrderRepo::mapDispute, orderId);
    }

    public static Dispute findOpenDispute(long orderId) {
        return Db.queryOne(DISPUTE_SELECT + "WHERE d.order_id = ? AND d.status = 'OPEN'",
                OrderRepo::mapDispute, orderId);
    }

    public static List<Dispute> listDisputes(String status) {
        if (status == null || status.isEmpty()) {
            return Db.query(DISPUTE_SELECT + "ORDER BY d.id DESC", OrderRepo::mapDispute);
        }
        return Db.query(DISPUTE_SELECT + "WHERE d.status = ? ORDER BY d.id DESC",
                OrderRepo::mapDispute, status);
    }

    public static Dispute findDispute(long id) {
        return Db.queryOne(DISPUTE_SELECT + "WHERE d.id = ?", OrderRepo::mapDispute, id);
    }

    private static Debt mapDebt(ResultSet rs) throws SQLException {
        Debt d = new Debt(
                Db.lng(rs, "id"),
                Db.lng(rs, "order_id"),
                Db.lng(rs, "user_id"),
                Db.intVal(rs, "amount_cents"),
                Db.str(rs, "status"),
                Db.str(rs, "note"),
                Db.str(rs, "created_at"),
                Db.str(rs, "paid_at"));
        try {
            d.setOrderNo(Db.str(rs, "order_no"));
            d.setUserName(Db.str(rs, "user_name"));
        } catch (SQLException ignore) {

        }
        return d;
    }

    private static final String DEBT_SELECT =
            "SELECT b.*, o.order_no, u.real_name AS user_name "
          + "FROM debts b JOIN orders o ON o.id = b.order_id JOIN users u ON u.id = b.user_id ";

    public static List<Debt> debtsByOrder(long orderId) {
        return Db.query(DEBT_SELECT + "WHERE b.order_id = ? ORDER BY b.id DESC", OrderRepo::mapDebt, orderId);
    }

    public static List<Debt> debtsByUser(long userId) {
        return Db.query(DEBT_SELECT + "WHERE b.user_id = ? ORDER BY b.id DESC", OrderRepo::mapDebt, userId);
    }

    public static List<Debt> listDebts(String status) {
        if (status == null || status.isEmpty()) {
            return Db.query(DEBT_SELECT + "ORDER BY b.id DESC", OrderRepo::mapDebt);
        }
        return Db.query(DEBT_SELECT + "WHERE b.status = ? ORDER BY b.id DESC", OrderRepo::mapDebt, status);
    }

    public static Debt findDebt(long id) {
        return Db.queryOne(DEBT_SELECT + "WHERE b.id = ?", OrderRepo::mapDebt, id);
    }

    public static List<Map<String, Object>> reviewsOfItem(long itemId) {
        return Db.query("SELECT r.*, u.real_name AS from_name FROM reviews r "
                + "JOIN users u ON u.id = r.from_user_id "
                + "WHERE r.target_type = 'ITEM' AND r.target_id = ? ORDER BY r.id DESC", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("rating", Db.intVal(rs, "rating"));
            m.put("comment", Db.str(rs, "comment"));
            m.put("fromName", Db.str(rs, "from_name"));
            m.put("createdAt", Db.str(rs, "created_at"));
            return m;
        }, itemId);
    }

    public static int countReview(long orderId, long fromUserId, String targetType) {
        return (int) Db.count("SELECT COUNT(*) FROM reviews WHERE order_id = ? AND from_user_id = ? "
                + "AND target_type = ?", orderId, fromUserId, targetType);
    }
}
