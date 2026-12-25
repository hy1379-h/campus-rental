package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.Item;
import com.campusrent.util.Dates;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ItemRepo {

    private ItemRepo() {
    }

    private static Item map(ResultSet rs) throws SQLException {
        Item item = new Item(
                Db.lng(rs, "id"),
                Db.lng(rs, "owner_id"),
                Db.str(rs, "title"),
                Db.str(rs, "category"),
                Db.str(rs, "description"),
                Db.intVal(rs, "value_cents"),
                Db.intVal(rs, "deposit_cents"),
                Db.intVal(rs, "price_per_day_cents"),
                Db.intVal(rs, "min_days"),
                Db.intVal(rs, "max_days"),
                Db.intVal(rs, "advance_days"),
                Db.str(rs, "cover_emoji", "📦"),
                Db.str(rs, "cover_color", "#5b5bd6"),
                Db.str(rs, "status"),
                Db.intVal(rs, "rent_count"),
                Db.intVal(rs, "rating_sum"),
                Db.intVal(rs, "rating_count"),
                Db.str(rs, "flaws_note", ""),
                Db.intVal(rs, "purchase_cents"),
                Db.str(rs, "purchased_at", ""),
                Db.intVal(rs, "maintain_cents"));
        try {
            item.setModel3dStatus(Db.str(rs, "model3d_status", "NONE"));
            item.setModel3dFile(Db.str(rs, "model3d_file", ""));
        } catch (SQLException ignore) {
        }
        return item;
    }

    private static Item mapWithOwner(ResultSet rs) throws SQLException {
        Item item = map(rs);
        item.setOwnerName(Db.str(rs, "owner_name", "匿名"));
        item.setOwnerCredit(Db.intVal(rs, "owner_credit"));
        item.setAccessoryCount(Db.intVal(rs, "acc_count"));
        item.setPhotoCount(Db.intVal(rs, "photo_count"));
        item.setCoverPhotoId(Db.lng(rs, "cover_photo_id"));
        return item;
    }

    private static final String BASE_SELECT =
            "SELECT i.*, u.real_name AS owner_name, u.credit_score AS owner_credit, "
          + "(SELECT COUNT(*) FROM item_accessories a WHERE a.item_id = i.id) AS acc_count, "
          + "(SELECT COUNT(*) FROM item_photos p WHERE p.item_id = i.id) AS photo_count, "
          + "(SELECT p.id FROM item_photos p WHERE p.item_id = i.id ORDER BY p.sort_no, p.id LIMIT 1) AS cover_photo_id "
          + "FROM items i JOIN users u ON u.id = i.owner_id ";

    private static String searchWhere(String category, String keyword, LocalDate start, LocalDate end,
                                      List<Object> params) {
        StringBuilder sql = new StringBuilder("WHERE i.status = 'ON_SHELF' ");
        if (category != null && !category.isEmpty()) {
            sql.append("AND i.category = ? ");
            params.add(category);
        }
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (i.title LIKE ? OR i.description LIKE ?) ");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }
        if (start != null && end != null) {

            sql.append("AND NOT EXISTS (SELECT 1 FROM availability_blocks b "
                    + "WHERE b.item_id = i.id AND b.start_date <= ? AND b.end_date >= ?) ");
            params.add(Dates.format(end));
            params.add(Dates.format(start));
        }
        return sql.toString();
    }

    private static String orderBy(String sort) {
        if ("newest".equals(sort)) {
            return "ORDER BY i.created_at DESC, i.id DESC ";
        }
        if ("price_asc".equals(sort)) {
            return "ORDER BY i.price_per_day_cents ASC, i.id DESC ";
        }
        if ("price_desc".equals(sort)) {
            return "ORDER BY i.price_per_day_cents DESC, i.id DESC ";
        }
        if ("deposit_asc".equals(sort)) {
            return "ORDER BY i.deposit_cents ASC, i.id DESC ";
        }
        if ("rating".equals(sort)) {
            return "ORDER BY (CASE WHEN i.rating_count = 0 THEN 0 ELSE i.rating_sum * 1.0 / i.rating_count END) DESC, "
                    + "i.rating_count DESC, i.id DESC ";
        }
        return "ORDER BY i.rent_count DESC, i.id DESC ";
    }

    public static List<Item> search(String category, String keyword, LocalDate start, LocalDate end) {
        return search(category, keyword, start, end, "hot", -1, 0);
    }

    public static List<Item> search(String category, String keyword, LocalDate start, LocalDate end,
                                    String sort, int limit, int offset) {
        List<Object> params = new ArrayList<Object>();
        String sql = BASE_SELECT + searchWhere(category, keyword, start, end, params) + orderBy(sort);
        if (limit > 0) {
            sql += "LIMIT ? OFFSET ? ";
            params.add(limit);
            params.add(Math.max(0, offset));
        }
        return Db.query(sql, ItemRepo::mapWithOwner, params.toArray());
    }

    public static long countSearch(String category, String keyword, LocalDate start, LocalDate end) {
        List<Object> params = new ArrayList<Object>();
        String where = searchWhere(category, keyword, start, end, params);
        return Db.count("SELECT COUNT(*) FROM items i " + where, params.toArray());
    }

    public static String createdAt(long itemId) {
        return Db.queryOne("SELECT created_at FROM items WHERE id = ?", rs -> Db.str(rs, "created_at"), itemId);
    }
    public static Item findById(long id) {
        return Db.queryOne(BASE_SELECT + "WHERE i.id = ?", ItemRepo::mapWithOwner, id);
    }

    public static List<Item> listByOwner(long ownerId) {
        return Db.query(BASE_SELECT + "WHERE i.owner_id = ? AND i.status <> 'DELETED' ORDER BY i.id DESC",
                ItemRepo::mapWithOwner, ownerId);
    }

    public static List<Item> listAll() {
        return Db.query(BASE_SELECT + "WHERE i.status <> 'DELETED' ORDER BY i.id DESC", ItemRepo::mapWithOwner);
    }

    public static List<Map<String, Object>> accessories(long itemId) {
        return Db.query("SELECT * FROM item_accessories WHERE item_id = ? ORDER BY id", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", Db.lng(rs, "id"));
            m.put("name", Db.str(rs, "name"));
            m.put("penaltyCents", Db.intVal(rs, "penalty_cents"));
            m.put("penaltyText", com.campusrent.util.Dicts.yuan(Db.intVal(rs, "penalty_cents")));
            return m;
        }, itemId);
    }

    public static List<Map<String, Object>> blocks(long itemId, LocalDate from, LocalDate to) {
        return Db.query("SELECT * FROM availability_blocks WHERE item_id = ? "
                + "AND start_date <= ? AND end_date >= ? ORDER BY start_date",
                rs -> {
                    Map<String, Object> m = new LinkedHashMap<String, Object>();
                    m.put("start", Db.str(rs, "start_date"));
                    m.put("end", Db.str(rs, "end_date"));
                    m.put("kind", Db.str(rs, "kind"));
                    m.put("label", "RENTED".equals(Db.str(rs, "kind")) ? "已租出" : "主人自用");
                    return m;
                }, itemId, Dates.format(to), Dates.format(from));
    }

    public static int insert(Item item) {
        String sql = "INSERT INTO items(owner_id, title, category, description, value_cents, deposit_cents, "
                + "price_per_day_cents, min_days, max_days, advance_days, cover_emoji, cover_color, "
                + "status, rent_count, rating_sum, rating_count, flaws_note, purchase_cents, purchased_at, "
                + "maintain_cents, created_at) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,0,0,0,?,?,?,?,?)";
        return (int) Db.insert(sql, item.getOwnerId(), item.getTitle(), item.getCategory(),
                item.getDescription(), item.getValueCents(), item.getDepositCents(), item.getPricePerDayCents(),
                item.getMinDays(), item.getMaxDays(), item.getAdvanceDays(),
                item.getCoverEmoji(), item.getCoverColor(), "ON_SHELF", item.getFlawsNote(),
                item.getRawPurchaseCents(), item.getPurchasedAt(), item.getMaintainCents(), Dates.now());
    }

    public static void updateStatus(long itemId, long ownerId, String status) {
        Db.update("UPDATE items SET status = ? WHERE id = ? AND owner_id = ?", status, itemId, ownerId);
    }

    /** 编辑物品基础资料（不改归属、状态、历史租借统计与 3D 状态）。 */
    public static void update(Item item) {
        Db.update("UPDATE items SET title = ?, category = ?, description = ?, value_cents = ?, deposit_cents = ?, "
                        + "price_per_day_cents = ?, min_days = ?, max_days = ?, advance_days = ?, cover_emoji = ?, "
                        + "cover_color = ?, flaws_note = ?, purchase_cents = ?, purchased_at = ?, maintain_cents = ? "
                        + "WHERE id = ? AND owner_id = ?",
                item.getTitle(), item.getCategory(), item.getDescription(), item.getValueCents(),
                item.getDepositCents(), item.getPricePerDayCents(), item.getMinDays(), item.getMaxDays(),
                item.getAdvanceDays(), item.getCoverEmoji(), item.getCoverColor(), item.getFlawsNote(),
                item.getRawPurchaseCents(), item.getPurchasedAt(), item.getMaintainCents(),
                item.getId(), item.getOwnerId());
    }

    public static void addBlock(long itemId, LocalDate start, LocalDate end, String kind,
                                Long orderId, String note) {
        Db.insert("INSERT INTO availability_blocks(item_id, start_date, end_date, kind, order_id, note) "
                + "VALUES(?,?,?,?,?,?)", itemId, Dates.format(start), Dates.format(end), kind, orderId, note);
    }

    public static void deleteBlock(long blockId, long itemId) {
        Db.update("DELETE FROM availability_blocks WHERE id = ? AND item_id = ?", blockId, itemId);
    }

    public static List<Map<String, Object>> manualBlocks(long itemId) {
        return Db.query("SELECT * FROM availability_blocks WHERE item_id = ? AND kind = 'BLOCKED' "
                + "ORDER BY start_date", rs -> {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", Db.lng(rs, "id"));
            m.put("start", Db.str(rs, "start_date"));
            m.put("end", Db.str(rs, "end_date"));
            m.put("note", Db.str(rs, "note"));
            return m;
        }, itemId);
    }
}
