package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.util.Audit;
import com.campusrent.util.Dates;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AuditRepo {

    private AuditRepo() {
    }

    public static void insert(Long actorId, String actorUsername, String actorName,
                              String action, String targetType, Long targetId,
                              String detail, String ip) {
        Db.insert("INSERT INTO audit_logs(actor_id, actor_username, actor_name, action, target_type, "
                        + "target_id, detail, ip, created_at) VALUES(?,?,?,?,?,?,?,?,?)",
                actorId, actorUsername, actorName, action, targetType, targetId, detail, ip, Dates.now());
    }

    private static String where(String keyword, String action, String from, String to, List<Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1 ");
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (actor_name LIKE ? OR actor_username LIKE ? OR detail LIKE ? OR ip LIKE ?) ");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (action != null && !action.isEmpty()) {
            sql.append("AND action = ? ");
            params.add(action);
        }
        if (from != null && !from.isEmpty()) {
            sql.append("AND created_at >= ? ");
            params.add(from);
        }
        if (to != null && !to.isEmpty()) {
            sql.append("AND created_at <= ? ");
            params.add(to);
        }
        return sql.toString();
    }

    public static long count(String keyword, String action, String from, String to) {
        List<Object> params = new ArrayList<Object>();
        String where = where(keyword, action, from, to, params);
        return Db.count("SELECT COUNT(*) FROM audit_logs" + where, params.toArray());
    }

    public static List<Map<String, Object>> search(String keyword, String action, String from, String to,
                                                   int limit, int offset) {
        List<Object> params = new ArrayList<Object>();
        String where = where(keyword, action, from, to, params);
        params.add(limit);
        params.add(offset);
        return Db.query("SELECT * FROM audit_logs" + where + "ORDER BY id DESC LIMIT ? OFFSET ?", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            long actorId = Db.lng(rs, "actor_id");
            boolean actorNull = rs.wasNull();
            long targetId = Db.lng(rs, "target_id");
            boolean targetNull = rs.wasNull();
            m.put("id", Db.lng(rs, "id"));
            m.put("actorId", actorNull ? null : Long.valueOf(actorId));
            m.put("actorUsername", Db.str(rs, "actor_username"));
            m.put("actorName", Db.str(rs, "actor_name"));
            String actionCode = Db.str(rs, "action");
            m.put("action", actionCode);
            m.put("actionLabel", Audit.label(actionCode));
            m.put("targetType", Db.str(rs, "target_type"));
            m.put("targetId", targetNull ? null : Long.valueOf(targetId));
            m.put("detail", Db.str(rs, "detail"));
            m.put("ip", Db.str(rs, "ip"));
            m.put("createdAt", Db.str(rs, "created_at"));
            return m;
        }, params.toArray());
    }
}
