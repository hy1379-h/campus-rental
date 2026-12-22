package com.campusrent.repo;

import com.campusrent.db.Db;
import com.campusrent.model.OrderPhoto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public final class PhotoRepo {

    private PhotoRepo() {
    }

    private static OrderPhoto map(ResultSet rs) throws SQLException {
        OrderPhoto p = new OrderPhoto(
                Db.lng(rs, "id"),
                Db.lng(rs, "order_id"),
                Db.str(rs, "stage"),
                Db.lng(rs, "uploader_id"),
                Db.str(rs, "file_name"),
                Db.str(rs, "sha256"),
                Db.str(rs, "accessory_name"),
                Db.str(rs, "created_at"));
        try {
            p.setUploaderName(Db.str(rs, "uploader_name"));
        } catch (SQLException ignore) {

        }
        return p;
    }

    private static final String SELECT =
            "SELECT p.*, u.real_name AS uploader_name FROM order_photos p "
          + "LEFT JOIN users u ON u.id = p.uploader_id ";

    public static List<OrderPhoto> byOrder(long orderId) {
        return Db.query(SELECT + "WHERE p.order_id = ? ORDER BY p.id", PhotoRepo::map, orderId);
    }

    public static List<OrderPhoto> byOrderAndStage(long orderId, String stage) {
        return Db.query(SELECT + "WHERE p.order_id = ? AND p.stage = ? ORDER BY p.id",
                PhotoRepo::map, orderId, stage);
    }

    public static OrderPhoto findById(long id) {
        return Db.queryOne(SELECT + "WHERE p.id = ?", PhotoRepo::map, id);
    }

    public static int count(long orderId, String stage) {
        return (int) Db.count("SELECT COUNT(*) FROM order_photos WHERE order_id = ? AND stage = ?",
                orderId, stage);
    }

    public static int countByUploader(long orderId, String stage, long uploaderId) {
        return (int) Db.count("SELECT COUNT(*) FROM order_photos "
                + "WHERE order_id = ? AND stage = ? AND uploader_id = ?", orderId, stage, uploaderId);
    }

    public static long insert(Connection conn, long orderId, String stage, long uploaderId,
                              String fileName, String sha256, String accessory) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO order_photos(order_id, stage, uploader_id, file_name, sha256, "
              + "accessory_name, created_at) VALUES(?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, orderId);
            ps.setString(2, stage);
            ps.setLong(3, uploaderId);
            ps.setString(4, fileName);
            ps.setString(5, sha256);
            ps.setString(6, accessory);
            ps.setString(7, com.campusrent.util.Dates.now());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
