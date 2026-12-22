package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.util.Dates;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EventRepo {

    private EventRepo() {
    }

    public static void track(long userId, String type, Long itemId, String category,
                             String keyword, int dwellMs) {
        Db.insert("INSERT INTO user_events(user_id, type, item_id, category, keyword, dwell_ms, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", userId, type, itemId, category, keyword, dwellMs, Dates.now());
    }

    public static List<Map<String, Object>> recent(long userId, int days, int limit) {
        String since = LocalDateTime.now().minusDays(days).format(Dates.DATETIME);
        return Db.query("SELECT type, item_id, category, keyword, dwell_ms, created_at FROM user_events "
                + "WHERE user_id = ? AND created_at >= ? ORDER BY id DESC LIMIT ?", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("type", Db.str(rs, "type"));
            long itemId = Db.lng(rs, "item_id");
            m.put("itemId", rs.wasNull() ? null : Long.valueOf(itemId));
            m.put("category", Db.str(rs, "category"));
            m.put("keyword", Db.str(rs, "keyword"));
            m.put("dwellMs", Db.intVal(rs, "dwell_ms"));
            m.put("createdAt", Db.str(rs, "created_at"));
            return m;
        }, userId, since, limit);
    }
}