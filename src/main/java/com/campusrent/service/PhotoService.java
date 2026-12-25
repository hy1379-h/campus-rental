package com.campusrent.service;

import com.campusrent.db.Db;
import com.campusrent.model.OrderPhoto;
import com.campusrent.model.ItemPhoto;
import com.campusrent.repo.ItemPhotoRepo;
import com.campusrent.repo.PhotoRepo;
import com.campusrent.util.Dates;
import com.campusrent.util.ImageUtil;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.servlet.http.Part;

public final class PhotoService {

    private PhotoService() {
    }

    public static final long MAX_SIZE = 5L * 1024 * 1024;

    private static final int FULL_MAX_WIDTH = 1600;

    private static final int THUMB_WIDTH = 320;

    private static final List<String> ALLOWED_EXT = Arrays.asList("jpg", "jpeg", "png", "webp");
    private static final List<String> STAGES = Arrays.asList(
            OrderPhoto.STAGE_HANDOVER, OrderPhoto.STAGE_PICKUP,
            OrderPhoto.STAGE_RETURN, OrderPhoto.STAGE_RECEIVE);

    public static String uploadDir() {
        return System.getProperty("campus.upload.dir", "data/uploads");
    }

    public static boolean isValidStage(String stage) {
        return STAGES.contains(stage);
    }

    public static String stageText(String stage) {
        return com.campusrent.util.Dicts.photoStageText(stage);
    }

    public static long saveOrderPhoto(long orderId, String stage, long uploaderId,
                                      String accessory, Part part) {
        if (!isValidStage(stage)) {
            throw new BookingService.BizException("照片环节不正确");
        }
        if (part == null || part.getSize() <= 0) {
            throw new BookingService.BizException("请选择要上传的照片");
        }
        if (part.getSize() > MAX_SIZE) {
            throw new BookingService.BizException("照片不能超过 5MB");
        }
        String ext = extension(part.getSubmittedFileName());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BookingService.BizException("只支持 jpg / png / webp 格式");
        }
        if (PhotoRepo.countByUploader(orderId, stage, uploaderId) >= 6) {
            throw new BookingService.BizException("该环节最多上传 6 张照片");
        }

        BufferedImage image;
        try (InputStream in = part.getInputStream()) {
            image = ImageUtil.decode(in);
        } catch (Exception ex) {
            image = null;
        }
        if (image == null) {
            throw new BookingService.BizException("图片无法解析，请换一张试试");
        }
        String prefix = stage.toLowerCase() + "-" + UUID.randomUUID().toString().replace("-", "");
        File dir = new File(uploadDir(), String.valueOf(orderId));
        String fileName = writePair(image, dir, prefix);
        String hash = sha256(new File(dir, fileName));
        String acc = accessory == null ? "" : accessory.trim();
        return Db.inTx(conn -> PhotoRepo.insert(conn, orderId, stage, uploaderId, fileName, hash, acc));
    }

    public static File resolveOrderPhoto(long orderId, String fileName, boolean thumb) {
        return resolve(new File(uploadDir(), String.valueOf(orderId)), fileName, thumb);
    }

    public static long saveItemPhoto(long itemId, Part part, int sortNo) {
        if (part == null || part.getSize() <= 0) {
            return 0L;
        }
        if (part.getSize() > MAX_SIZE) {
            throw new BookingService.BizException("单张照片不能超过 5MB");
        }
        String ext = extension(part.getSubmittedFileName());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BookingService.BizException("只支持 jpg / png / webp 格式");
        }
        if (ItemPhotoRepo.count(itemId) >= 8) {
            throw new BookingService.BizException("每件物品最多 8 个角度照片");
        }
        BufferedImage image;
        try (InputStream in = part.getInputStream()) {
            image = ImageUtil.decode(in);
        } catch (Exception ex) {
            image = null;
        }
        if (image == null) {
            throw new BookingService.BizException("图片无法解析，请换一张试试");
        }
        String prefix = "item-" + UUID.randomUUID().toString().replace("-", "");
        File dir = new File(new File(uploadDir(), "items"), String.valueOf(itemId));
        String fileName = writePair(image, dir, prefix);
        return ItemPhotoRepo.insert(itemId, fileName, sortNo);
    }

    /** 编辑物品时替换某个角度的照片：新图写入成功后删除旧记录与旧文件。 */
    public static long replaceItemPhoto(long itemId, Part part, int sortNo) {
        if (part == null || part.getSize() <= 0) {
            return 0L;
        }
        List<ItemPhoto> old = ItemPhotoRepo.byItemAndSlot(itemId, sortNo);
        if (old.isEmpty()) {
            return saveItemPhoto(itemId, part, sortNo);
        }
        if (part.getSize() > MAX_SIZE) {
            throw new BookingService.BizException("单张照片不能超过 5MB");
        }
        String ext = extension(part.getSubmittedFileName());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BookingService.BizException("只支持 jpg / png / webp 格式");
        }
        BufferedImage image;
        try (InputStream in = part.getInputStream()) {
            image = ImageUtil.decode(in);
        } catch (Exception ex) {
            image = null;
        }
        if (image == null) {
            throw new BookingService.BizException("图片无法解析，请换一张试试");
        }
        String prefix = "item-" + UUID.randomUUID().toString().replace("-", "");
        File dir = new File(new File(uploadDir(), "items"), String.valueOf(itemId));
        String fileName = writePair(image, dir, prefix);
        long newId = ItemPhotoRepo.insert(itemId, fileName, sortNo);
        for (ItemPhoto o : old) {
            ItemPhotoRepo.delete(o.getId(), itemId);
            deleteItemPhotoFiles(itemId, o.getFileName());
        }
        return newId;
    }

    public static void deleteItemPhotoFiles(long itemId, String fileName) {
        try {
            File full = resolveItemPhoto(itemId, fileName, false);
            if (full != null && full.isFile()) {
                full.delete();
            }
            File thumb = resolveItemPhoto(itemId, fileName, true);
            if (thumb != null && thumb.isFile()) {
                thumb.delete();
            }
        } catch (Exception ignore) {
        }
    }

    public static File resolveItemPhoto(long itemId, String fileName, boolean thumb) {
        return resolve(new File(new File(uploadDir(), "items"), String.valueOf(itemId)), fileName, thumb);
    }

    public static long saveOrderImage(long orderId, String stage, long uploaderId,
                                      BufferedImage image, String accessory) {
        String prefix = stage.toLowerCase() + "-" + UUID.randomUUID().toString().replace("-", "");
        File dir = new File(uploadDir(), String.valueOf(orderId));
        String fileName = writePair(image, dir, prefix);
        if (fileName == null) {
            return 0L;
        }
        String hash = sha256(new File(dir, fileName));
        return Db.insert("INSERT INTO order_photos(order_id, stage, uploader_id, file_name, sha256, "
                + "accessory_name, created_at) VALUES(?,?,?,?,?,?,?)",
                orderId, stage, uploaderId, fileName, hash, accessory == null ? "" : accessory, Dates.now());
    }

    public static long saveItemImage(long itemId, BufferedImage image, int sortNo) {
        String prefix = "item-" + UUID.randomUUID().toString().replace("-", "");
        File dir = new File(new File(uploadDir(), "items"), String.valueOf(itemId));
        String fileName = writePair(image, dir, prefix);
        if (fileName == null) {
            return 0L;
        }
        return ItemPhotoRepo.insert(itemId, fileName, sortNo);
    }

    private static String writePair(BufferedImage image, File dir, String prefix) {
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BookingService.BizException("图片目录创建失败");
        }
        try {
            BufferedImage full = ImageUtil.fitWidth(image, FULL_MAX_WIDTH);
            BufferedImage thumb = ImageUtil.fitWidth(image, THUMB_WIDTH);
            String name = prefix + ".jpg";
            ImageUtil.writeJpeg(full, new File(dir, name), 0.85f);
            ImageUtil.writeJpeg(thumb, new File(dir, thumbName(name)), 0.8f);
            return name;
        } catch (Exception ex) {
            throw new BookingService.BizException("图片保存失败：" + ex.getMessage());
        }
    }

    private static File resolve(File dir, String fileName, boolean thumb) {
        if (fileName == null || !fileName.matches("[A-Za-z0-9_.-]+")) {
            return null;
        }
        File f = new File(dir, thumb ? thumbName(fileName) : fileName);
        return f.exists() ? f : null;
    }

    public static String thumbName(String fileName) {
        if (fileName == null) {
            return "";
        }
        return fileName.endsWith(".jpg")
                ? fileName.substring(0, fileName.length() - 4) + "_thumb.jpg" : fileName;
    }

    private static String extension(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
    }

    private static String sha256(File file) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(Files.readAllBytes(file.toPath()));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            return "";
        }
    }
}
