package com.campusrent.service;

import com.campusrent.db.Db;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StatsService {

    private StatsService() {
    }

    public static Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("items", Db.count("SELECT COUNT(*) FROM items WHERE status <> 'DELETED'"));
        m.put("onShelf", Db.count("SELECT COUNT(*) FROM items WHERE status = 'ON_SHELF'"));
        m.put("orders", Db.count("SELECT COUNT(*) FROM orders"));
        m.put("activeOrders", Db.count("SELECT COUNT(*) FROM orders WHERE status NOT IN ('COMPLETED','CANCELLED')"));
        m.put("completed", Db.count("SELECT COUNT(*) FROM orders WHERE status = 'COMPLETED'"));
        m.put("gmv", Db.count("SELECT COALESCE(SUM(rent_cents),0) FROM orders WHERE status = 'COMPLETED'"));
        m.put("depositHeld", Db.count("SELECT COALESCE(SUM(deposit_frozen),0) FROM orders WHERE deposit_status = 'FROZEN'"));
        m.put("depositPool", Db.count("SELECT COALESCE(SUM(available_cents + frozen_cents),0) FROM deposit_accounts"));
        m.put("depositFrozenAll", Db.count("SELECT COALESCE(SUM(frozen_cents),0) FROM deposit_accounts"));
        m.put("photoCount", Db.count("SELECT COUNT(*) FROM order_photos"));
        m.put("openClaims", Db.count("SELECT COUNT(*) FROM claims WHERE status = 'OPEN'"));
        m.put("claims", Db.count("SELECT COUNT(*) FROM claims"));
        m.put("openDisputes", Db.count("SELECT COUNT(*) FROM disputes WHERE status = 'OPEN'"));
        m.put("disputes", Db.count("SELECT COUNT(*) FROM disputes"));
        m.put("openDebts", Db.count("SELECT COUNT(*) FROM debts WHERE status = 'OPEN'"));
        m.put("debtAmount", Db.count("SELECT COALESCE(SUM(amount_cents),0) FROM debts WHERE status = 'OPEN'"));
        m.put("overdue", Db.count("SELECT COUNT(*) FROM orders WHERE status = 'OVERDUE'"));
        long orders = ((Number) m.get("orders")).longValue();
        long claims = ((Number) m.get("claims")).longValue();
        m.put("disputeRate", orders == 0 ? 0.0 : Math.round(claims * 1000.0 / orders) / 10.0);
        m.put("students", Db.count("SELECT COUNT(*) FROM users WHERE role = 'STUDENT'"));
        m.put("gmvText", com.campusrent.util.Dicts.yuan(((Number) m.get("gmv")).intValue()));
        m.put("depositHeldText", com.campusrent.util.Dicts.yuan(((Number) m.get("depositHeld")).intValue()));
        m.put("debtAmountText", com.campusrent.util.Dicts.yuan(((Number) m.get("debtAmount")).intValue()));
        m.put("depositPoolText", com.campusrent.util.Dicts.yuan(((Number) m.get("depositPool")).intValue()));
        m.put("depositFrozenAllText", com.campusrent.util.Dicts.yuan(((Number) m.get("depositFrozenAll")).intValue()));
        return m;
    }

    public static List<Map<String, Object>> categoryStats() {
        return Db.query("SELECT i.category, COUNT(DISTINCT i.id) AS cnt, COALESCE(SUM(o.rent_cents),0) AS income "
                + "FROM items i LEFT JOIN orders o ON o.item_id = i.id AND o.status = 'COMPLETED' "
                + "WHERE i.status <> 'DELETED' "
                + "GROUP BY i.category ORDER BY cnt DESC", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("category", Db.str(rs, "category"));
            m.put("count", Db.intVal(rs, "cnt"));
            m.put("income", com.campusrent.util.Dicts.yuan(Db.intVal(rs, "income")));
            return m;
        });
    }

    public static List<Map<String, Object>> topItems(int limit) {
        return Db.query("SELECT i.id, i.title, i.cover_emoji, i.cover_color, i.category, i.rent_count, "
                + "(SELECT p.id FROM item_photos p WHERE p.item_id = i.id ORDER BY p.sort_no, p.id LIMIT 1) AS cover_photo_id, "
                + "COALESCE(SUM(CASE WHEN o.status = 'COMPLETED' THEN o.rent_cents ELSE 0 END),0) AS income "
                + "FROM items i LEFT JOIN orders o ON o.item_id = i.id "
                + "WHERE i.status <> 'DELETED' "
                + "GROUP BY i.id, i.title, i.cover_emoji, i.cover_color, i.category, i.rent_count "
                + "ORDER BY income DESC, i.rent_count DESC LIMIT ?", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", Db.lng(rs, "id"));
            m.put("title", Db.str(rs, "title"));
            m.put("emoji", Db.str(rs, "cover_emoji"));
            long photoId = Db.lng(rs, "cover_photo_id");
            m.put("photoId", rs.wasNull() ? 0 : photoId);
            m.put("color", Db.str(rs, "cover_color"));
            m.put("category", Db.str(rs, "category"));
            m.put("rentCount", Db.intVal(rs, "rent_count"));
            m.put("income", com.campusrent.util.Dicts.yuan(Db.intVal(rs, "income")));
            return m;
        }, limit);
    }
}
