package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.ItemPhoto;
import com.campusrent.util.Dates;
import java.util.List;

public final class ItemPhotoRepo {

    private ItemPhotoRepo() {
    }

    public static List<ItemPhoto> byItem(long itemId) {
        return Db.query("SELECT * FROM item_photos WHERE item_id = ? ORDER BY sort_no, id", rs -> new ItemPhoto(
                Db.lng(rs, "id"),
                Db.lng(rs, "item_id"),
                Db.str(rs, "file_name"),
                Db.intVal(rs, "sort_no")), itemId);
    }

    public static int count(long itemId) {
        return (int) Db.count("SELECT COUNT(*) FROM item_photos WHERE item_id = ?", itemId);
    }

    public static List<ItemPhoto> byItemAndSlot(long itemId, int sortNo) {
        return Db.query("SELECT * FROM item_photos WHERE item_id = ? AND sort_no = ? ORDER BY id",
                rs -> new ItemPhoto(Db.lng(rs, "id"), Db.lng(rs, "item_id"),
                        Db.str(rs, "file_name"), Db.intVal(rs, "sort_no")), itemId, sortNo);
    }

    public static long insert(long itemId, String fileName, int sortNo) {
        return Db.insert("INSERT INTO item_photos(item_id, file_name, sort_no, created_at) VALUES(?,?,?,?)",
                itemId, fileName, sortNo, Dates.now());
    }

    public static ItemPhoto findById(long id) {
        return Db.queryOne("SELECT * FROM item_photos WHERE id = ?", rs -> new ItemPhoto(
                Db.lng(rs, "id"),
                Db.lng(rs, "item_id"),
                Db.str(rs, "file_name"),
                Db.intVal(rs, "sort_no")), id);
    }

    public static void delete(long photoId, long itemId) {
        Db.update("DELETE FROM item_photos WHERE id = ? AND item_id = ?", photoId, itemId);
    }
}
