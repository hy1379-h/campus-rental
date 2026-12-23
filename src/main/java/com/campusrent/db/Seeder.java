package com.campusrent.db;

import com.campusrent.model.Item;
import com.campusrent.model.OrderPhoto;
import com.campusrent.repo.ItemRepo;
import com.campusrent.service.PhotoService;
import com.campusrent.util.Dates;
import com.campusrent.util.Passwords;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;

public final class Seeder {

    private Seeder() {
    }

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static String ts(int daysAgo, int hour) {
        return LocalDateTime.now().minusDays(daysAgo)
                .withHour(hour).withMinute((int) (Math.random() * 50) + 5).withSecond(0)
                .format(TS);
    }

    private static String ts(int daysAgo) {
        return ts(daysAgo, 10);
    }

    public static void seedIfEmpty() {
        if (Db.count("SELECT COUNT(*) FROM users") > 0) {
            return;
        }
        String pwd = Passwords.hash("123456");

        long admin = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "admin", pwd, "林舟（管理员）", "-", "ADMIN", 100, ts(120));
        long zhangwei = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "zhangwei", pwd, "张三", "2023110100001", "STUDENT", 96, ts(90));
        long lina = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "lina", pwd, "李四", "2023110200002", "STUDENT", 88, ts(25));
        long wanghao = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "wanghao", pwd, "王浩", "2022220100003", "STUDENT", 100, ts(100));
        long chenjing = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "chenjing", pwd, "陈静", "2021110100004", "STUDENT", 72, ts(10));

        long zhaomin = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "zhaomin", pwd, "赵敏", "2023110300005", "STUDENT", 78, ts(20));
        long sunyue = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "sunyue", pwd, "孙悦", "2022220200006", "STUDENT", 82, ts(40));
        long zhoutao = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "zhoutao", pwd, "周涛", "2021110200007", "STUDENT", 70, ts(3));
        long wudi = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "wudi", pwd, "吴迪", "2023110400008", "STUDENT", 65, ts(2));
        long fenglei = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "fenglei", pwd, "冯磊", "2022220300009", "STUDENT", 91, ts(50));
        long hejing = Db.insert("INSERT INTO users(username, password, real_name, student_no, role, credit_score, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", "hejing", pwd, "何静", "2021110300010", "STUDENT", 100, ts(15));

        long camera = item(wanghao, "索尼 A7M3 微单 + 24-70 镜头", "摄影器材",
                "毕业照、社团活动拍摄都能用。机身有轻微使用痕迹，功能完好，配两块电池和 64G 卡。",
                1200000, 200000, 8000, 1, 7, 45, "📷", "#6366f1");
        long drone = item(wanghao, "大疆 Mini 3 无人机", "摄影器材",
                "空拍校园全景很出片，含遥控器、备用桨叶和收纳包。首次使用会教基本操作。",
                900000, 150000, 12000, 1, 5, 30, "🚁", "#0ea5e9");
        long tent = item(zhangwei, "露营帐篷套装（4 人）", "户外装备",
                "含帐篷、防潮垫、两个睡袋和地钉包，周末露营一次搞定。",
                180000, 50000, 3000, 1, 10, 60, "⛺", "#10b981");
        long suit = item(lina, "正装西装一套（175/92A）", "服饰正装",
                "答辩、面试、宣讲会都能穿，已干洗。含西装外套、西裤、领带。",
                150000, 30000, 2500, 1, 7, 30, "🤵", "#8b5cf6");
        long projector = item(zhangwei, "爱普生投影仪", "数码设备",
                "社团开会、宿舍看电影用。1080P，自带 HDMI 线，亮度够用。",
                400000, 80000, 4000, 1, 15, 30, "📽️", "#f59e0b");
        long drill = item(wanghao, "博世电钻套装", "工具五金",
                "装家具、打孔都能用，含各种钻头和批头。注意安全，用完请清理木屑。",
                90000, 20000, 1500, 1, 7, 30, "🛠️", "#64748b");
        long guitar = item(lina, "雅马哈 F310 民谣吉他", "乐器",
                "入门级民谣吉他，音准不错，配琴包、变调夹和备用弦。",
                150000, 30000, 2000, 3, 30, 60, "🎸", "#ef4444");
        long cart = item(chenjing, "露营折叠推车", "户外装备",
                "搬东西、露营拉装备都方便，承重 80kg。",
                60000, 20000, 1800, 1, 5, 30, "🛒", "#14b8a6");
        long sw = item(zhangwei, "任天堂 Switch + 4 款游戏", "数码设备",
                "含主机、底座、两个手柄和 4 张卡带（塞尔达、马车 8、健身环、双人成行）。",
                200000, 60000, 3500, 1, 7, 30, "🎮", "#f43f5e");
        long luggage = item(lina, "28 寸行李箱", "出行",
                "回家、实习出差都能用，万向轮很顺滑，带海关锁。",
                50000, 20000, 1200, 1, 15, 30, "🧳", "#3b82f6");
        long table = item(chenjing, "折叠桌椅套装", "户外装备",
                "摆摊、露营、社团招新都能用，一桌四椅，收纳后不占地方。",
                40000, 15000, 1000, 1, 7, 30, "🪑", "#84cc16");

        accessory(camera, "机身", 300000);
        accessory(camera, "24-70 镜头", 400000);
        accessory(camera, "电池 ×2", 20000);
        accessory(camera, "充电器", 10000);
        accessory(camera, "相机包", 8000);
        accessory(camera, "64G 存储卡", 6000);
        accessory(drone, "遥控器", 30000);
        accessory(drone, "备用桨叶 ×3", 5000);
        accessory(drone, "电池 ×2", 40000);
        accessory(drone, "收纳包", 8000);
        accessory(tent, "帐篷主体", 30000);
        accessory(tent, "防潮垫", 5000);
        accessory(tent, "睡袋 ×2", 15000);
        accessory(tent, "地钉包", 3000);
        accessory(suit, "西装外套", 20000);
        accessory(suit, "西裤", 8000);
        accessory(suit, "领带", 3000);
        accessory(projector, "投影仪主机", 70000);
        accessory(projector, "HDMI 线", 3000);
        accessory(projector, "遥控器", 5000);
        accessory(projector, "电源适配器", 8000);
        accessory(sw, "主机", 40000);
        accessory(sw, "底座", 10000);
        accessory(sw, "手柄 ×2", 12000);
        accessory(sw, "游戏卡带 ×4", 20000);
        accessory(guitar, "吉他本体", 100000);
        accessory(guitar, "琴包", 20000);
        accessory(guitar, "变调夹", 3000);
        accessory(guitar, "备用琴弦", 5000);

        itemPhoto(camera, "camera-1.jpg", 0);
        itemPhoto(camera, "camera-2.jpg", 1);
        itemPhoto(camera, "camera-3.jpg", 2);
        itemPhoto(camera, "camera-4.jpg", 3);
        itemPhoto(drone, "drone-1.jpg", 0);
        itemPhoto(drone, "drone-2.jpg", 1);
        itemPhoto(tent, "tent-1.jpg", 0);
        itemPhoto(tent, "tent-2.jpg", 1);
        itemPhoto(tent, "tent-3.jpg", 2);
        itemPhoto(suit, "suit-1.jpg", 0);
        itemPhoto(suit, "suit-2.jpg", 1);
        itemPhoto(suit, "suit-3.jpg", 2);
        itemPhoto(projector, "projector-1.jpg", 0);
        itemPhoto(drill, "drill-1.jpg", 0);
        itemPhoto(guitar, "guitar-1.jpg", 0);
        itemPhoto(guitar, "guitar-2.jpg", 1);
        itemPhoto(sw, "switch-1.jpg", 0);
        itemPhoto(luggage, "luggage-1.jpg", 0);
        itemPhoto(table, "table-1.jpg", 0);

        flaws(camera, "机身右侧有一道细划痕（不影响使用）；镜头卡口有轻微磨损，已如实拍照。");
        flaws(drone, "备用桨叶有 2 片边缘发白，属于正常使用痕迹；电池循环 23 次。");
        flaws(guitar, "琴颈第 3 品附近有轻微使用痕迹，音准正常；琴包拉链有一处修补。");

        account(admin, 0, 0, ts(120));
        account(wanghao, 300000, 0, ts(100));
        account(zhangwei, 200000, 60000, ts(90));
        account(lina, 150000, 20000, ts(25));
        account(chenjing, 130000, 0, ts(10));
        account(zhaomin, 50000, 0, ts(20));
        account(sunyue, 80000, 0, ts(40));
        account(fenglei, 100000, 0, ts(50));
        account(hejing, 60000, 0, ts(15));

        history(zhangwei, lina, suit, 1, 80, 2, 5000);
        history(zhangwei, wanghao, drill, 2, 70, 1, 1500);
        history(zhangwei, chenjing, cart, 3, 60, 2, 3600);
        history(zhangwei, lina, luggage, 4, 50, 3, 3600);
        history(zhangwei, chenjing, table, 5, 40, 2, 2000);
        history(zhangwei, lina, guitar, 6, 30, 3, 6000);

        history(wanghao, zhangwei, projector, 7, 75, 4, 16000);
        history(wanghao, lina, suit, 8, 65, 2, 5000);
        history(wanghao, chenjing, cart, 9, 55, 3, 5400);
        history(wanghao, zhangwei, tent, 10, 45, 2, 6000);
        history(wanghao, lina, guitar, 11, 35, 3, 6000);
        history(wanghao, chenjing, table, 12, 20, 2, 2000);

        history(lina, wanghao, drill, 13, 18, 1, 1500);
        history(lina, zhangwei, tent, 14, 12, 2, 6000);
        history(lina, chenjing, cart, 15, 8, 2, 3600);

        for (int i = 0; i < 27; i++) {
            long renter = (i % 2 == 0) ? chenjing : lina;
            history(renter, wanghao, camera, 20 + i, 300 - i * 10, 2, 24000);
        }
        for (int i = 0; i < 4; i++) {
            history(chenjing, wanghao, drone, 60 + i, 70 - i * 12, 1, 12000);
        }

        purchase(camera, 1200000, "2025-09-10", 0);
        purchase(drone, 900000, "2025-11-02", 12000);
        purchase(projector, 400000, "2025-06-18", 0);
        purchase(tent, 180000, "2025-03-22", 5000);
        purchase(guitar, 150000, "2025-01-15", 0);
        purchase(sw, 200000, "2026-02-08", 0);
        purchase(suit, 150000, "2024-09-01", 8000);

        LocalDate today = LocalDate.now();

        long orderA = order("R260001", projector, chenjing, zhangwei,
                today.minusDays(10), today.minusDays(7), 4, 16000, 80000, 80000, 0, "RELEASED", "COMPLETED", ts(12));
        hold(chenjing, orderA, 80000, ts(12));
        log(orderA, null, "PENDING_OWNER", chenjing, "提交租借申请，已冻结保证金 ¥800", ts(12));
        log(orderA, "PENDING_OWNER", "PENDING_PICKUP", zhangwei, "主人确认出租，等待租客取件", ts(12));
        log(orderA, "PENDING_PICKUP", "IN_USE", chenjing, "取件完成（已留出手/到手照片），已确认配件：投影仪主机、HDMI 线、遥控器、电源适配器", ts(10));
        log(orderA, "IN_USE", "PENDING_ACCEPT", chenjing, "租客已归还并上传交还照片，等待主人验收", ts(7));
        log(orderA, "PENDING_ACCEPT", "COMPLETED", zhangwei, "验收通过，保证金已解冻", ts(7));
        unfreeze(chenjing, orderA, 80000, ts(7), "验收合格，解冻保证金");
        block(projector, today.minusDays(10), today.minusDays(7), "RENTED", orderA, "订单 R260001");
        photo(orderA, OrderPhoto.STAGE_HANDOVER, zhangwei, "projector-1.jpg", "投影仪主机");
        photo(orderA, OrderPhoto.STAGE_PICKUP, chenjing, "projector-1.jpg", "投影仪主机");
        photo(orderA, OrderPhoto.STAGE_RETURN, chenjing, "projector-1.jpg", "投影仪主机");
        photo(orderA, OrderPhoto.STAGE_RECEIVE, zhangwei, "projector-1.jpg", "投影仪主机");

        long orderB = order("R260002", camera, zhangwei, wanghao,
                today.minusDays(1), today.plusDays(1), 3, 24000, 200000, 160000, 40000, "FROZEN", "IN_USE", ts(2));
        hold(zhangwei, orderB, 160000, ts(2));
        log(orderB, null, "PENDING_OWNER", zhangwei, "提交租借申请，已冻结保证金 ¥1,600，授信抵扣 ¥400", ts(2));
        log(orderB, "PENDING_OWNER", "PENDING_PICKUP", wanghao, "主人确认出租，等待租客取件", ts(2));
        log(orderB, "PENDING_PICKUP", "IN_USE", zhangwei, "取件完成（已留出手/到手照片），已确认配件：机身、24-70 镜头、电池 ×2、充电器、相机包、64G 存储卡", ts(1));
        block(camera, today.minusDays(1), today.plusDays(1), "RENTED", orderB, "订单 R260002");
        photo(orderB, OrderPhoto.STAGE_HANDOVER, wanghao, "camera-1.jpg", "机身");
        photo(orderB, OrderPhoto.STAGE_HANDOVER, wanghao, "camera-2.jpg", "24-70 镜头");
        photo(orderB, OrderPhoto.STAGE_PICKUP, zhangwei, "camera-3.jpg", "机身");

        long orderC = order("R260003", suit, zhangwei, lina,
                today.plusDays(2), today.plusDays(3), 2, 5000, 30000, 10000, 20000, "FROZEN", "PENDING_OWNER", ts(0));
        hold(zhangwei, orderC, 10000, ts(0));
        log(orderC, null, "PENDING_OWNER", zhangwei, "提交租借申请，已冻结保证金 ¥100，授信抵扣 ¥200", ts(0));
        block(suit, today.plusDays(2), today.plusDays(3), "RENTED", orderC, "订单 R260003");

        long orderD = order("R260004", sw, lina, zhangwei,
                today.minusDays(3), today, 4, 14000, 60000, 40000, 20000, "FROZEN", "PENDING_ACCEPT", ts(4));
        hold(lina, orderD, 40000, ts(4));
        log(orderD, null, "PENDING_OWNER", lina, "提交租借申请，已冻结保证金 ¥400，授信抵扣 ¥200", ts(4));
        log(orderD, "PENDING_OWNER", "PENDING_PICKUP", zhangwei, "主人确认出租，等待租客取件", ts(4));
        log(orderD, "PENDING_PICKUP", "IN_USE", lina, "取件完成（已留出手/到手照片），已确认配件：主机、底座、手柄 ×2、游戏卡带 ×4", ts(3));
        log(orderD, "IN_USE", "PENDING_ACCEPT", lina, "租客已归还并上传交还照片，等待主人验收", ts(0));
        block(sw, today.minusDays(3), today, "RENTED", orderD, "订单 R260004");
        photo(orderD, OrderPhoto.STAGE_HANDOVER, zhangwei, "switch-1.jpg", "主机");
        photo(orderD, OrderPhoto.STAGE_PICKUP, lina, "switch-1.jpg", "主机");
        photo(orderD, OrderPhoto.STAGE_RETURN, lina, "switch-1.jpg", "主机");

        long orderE = order("R260005", guitar, chenjing, lina,
                today.minusDays(2), today.plusDays(2), 5, 10000, 30000, 30000, 0, "FROZEN", "IN_USE", ts(3));
        hold(chenjing, orderE, 30000, ts(3));
        log(orderE, null, "PENDING_OWNER", chenjing, "提交租借申请，已冻结保证金 ¥300", ts(3));
        log(orderE, "PENDING_OWNER", "PENDING_PICKUP", lina, "主人确认出租，等待租客取件", ts(3));
        log(orderE, "PENDING_PICKUP", "IN_USE", chenjing, "取件完成（已留出手/到手照片），已确认配件：吉他本体、琴包、变调夹、备用琴弦", ts(2));
        block(guitar, today.minusDays(2), today.plusDays(2), "RENTED", orderE, "订单 R260005");
        photo(orderE, OrderPhoto.STAGE_HANDOVER, lina, "guitar-1.jpg", "吉他本体");
        photo(orderE, OrderPhoto.STAGE_PICKUP, chenjing, "guitar-1.jpg", "吉他本体");
        Db.insert("INSERT INTO disputes(order_id, renter_id, reason, evidence, status, created_at) VALUES(?,?,?,?,?,?)",
                orderE, chenjing,
                "琴颈第 3 品有明显裂纹，描述里说「音准不错」，实际弹到那根弦会打品。",
                "到手照片第 1 张 + 现场录音 1 段", "OPEN", ts(1));

        block(tent, today.plusDays(5), today.plusDays(6), "BLOCKED", null, "主人自用（周末露营）");

        Db.update("UPDATE items SET rent_count = (SELECT COUNT(*) FROM orders o WHERE o.item_id = items.id AND o.status <> 'CANCELLED')");
        Db.update("UPDATE items SET model3d_status = 'DEMO' WHERE model3d_status = 'NONE'");
        Db.insert("INSERT INTO reviews(order_id, from_user_id, target_type, target_id, rating, comment, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", orderA, chenjing, "ITEM", projector, 5, "投影很清晰，主人还多送了一根 HDMI 线，很爽快。", ts(6));
        Db.insert("INSERT INTO reviews(order_id, from_user_id, target_type, target_id, rating, comment, created_at) "
                + "VALUES(?,?,?,?,?,?,?)", orderA, zhangwei, "RENTER", chenjing, 5, "按时归还，设备保护得很好。", ts(6));
        Db.update("UPDATE items SET rating_sum = 5, rating_count = 1 WHERE id = ?", projector);

        credit(chenjing, 2, "按时归还，信用加分", orderA, ts(7));
        credit(chenjing, 5, "通过校园实名认证", null, ts(45));
        credit(chenjing, -5, "租借超期 1 天", null, ts(35));
        credit(chenjing, -10, "确认后取消租借（爽约）", null, ts(25));
        credit(chenjing, -15, "损坏物品，理赔成立", null, ts(220));
        credit(chenjing, -5, "租借超期 1 天", null, ts(60));

        credit(zhangwei, 5, "通过校园实名认证", null, ts(85));
        credit(zhangwei, -10, "确认后取消租借（爽约）", null, ts(55));
        credit(zhangwei, -5, "租借超期 1 天", null, ts(40));
        for (int i = 0; i < 6; i++) {
            credit(zhangwei, 2, "按时归还，信用加分", null, ts(70 - i * 8));
        }

        credit(lina, 5, "通过校园实名认证", null, ts(20));
        credit(lina, -15, "损坏物品，理赔成立", null, ts(200));
        credit(lina, -5, "租借超期 1 天", null, ts(30));
        for (int i = 0; i < 3; i++) {
            credit(lina, 2, "按时归还，信用加分", null, ts(16 - i * 3));
        }

        credit(wanghao, 5, "通过校园实名认证", null, ts(95));
    }

    private static long item(long ownerId, String title, String category, String desc,
                             int valueCents, int deposit, int pricePerDay, int minDays, int maxDays, int advanceDays,
                             String emoji, String color) {
        Item item = new Item(0, ownerId, title, category, desc, valueCents, deposit, pricePerDay,
                minDays, maxDays, advanceDays, emoji, color, "ON_SHELF", 0, 0, 0, "",
                0, "", 0);
        return ItemRepo.insert(item);
    }

    private static void accessory(long itemId, String name, int penalty) {
        Db.insert("INSERT INTO item_accessories(item_id, name, penalty_cents) VALUES(?,?,?)",
                itemId, name, penalty);
    }

    private static long order(String no, long itemId, long renterId, long ownerId,
                              LocalDate start, LocalDate end, int days, int rent,
                              int deposit, int frozen, int creditUsed, String depositStatus, String status,
                              String createdAt) {
        return Db.insert("INSERT INTO orders(order_no, item_id, renter_id, owner_id, start_date, end_date, days, "
                + "rent_cents, deposit_cents, deposit_frozen, credit_used_cents, deposit_status, status, "
                + "created_at, updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                no, itemId, renterId, ownerId, Dates.format(start), Dates.format(end), days,
                rent, deposit, frozen, creditUsed, depositStatus, status, createdAt, createdAt);
    }

    private static void history(long renterId, long ownerId, long itemId, int seq, int daysAgo, int days, int rent) {
        LocalDate start = LocalDate.now().minusDays(daysAgo);
        LocalDate end = start.plusDays(days - 1L);
        Db.insert("INSERT INTO orders(order_no, item_id, renter_id, owner_id, start_date, end_date, days, "
                + "rent_cents, deposit_cents, deposit_frozen, credit_used_cents, deposit_status, status, "
                + "created_at, updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                "H" + (260000 + seq), itemId, renterId, ownerId, Dates.format(start), Dates.format(end),
                days, rent, 0, 0, 0, "RELEASED", "COMPLETED", ts(daysAgo + days), ts(daysAgo + days));
    }

    private static void account(long userId, int initial, int creditUsed, String at) {
        Db.insert("INSERT INTO deposit_accounts(user_id, available_cents, frozen_cents, credit_used_cents, "
                + "total_in_cents, total_out_cents, updated_at) VALUES(?,?,0,?,?,0,?)",
                userId, initial, creditUsed, initial, at);
        if (initial > 0) {
            Db.insert("INSERT INTO deposit_txns(user_id, type, amount_cents, order_id, note, created_at) "
                    + "VALUES(?,?,?,?,?,?)", userId, "DEPOSIT", initial, null, "初始化保证金账户（微信转账）", at);
        }
    }

    private static void hold(long userId, long orderId, int amount, String at) {
        Db.update("UPDATE deposit_accounts SET available_cents = available_cents - ?, "
                + "frozen_cents = frozen_cents + ?, updated_at = ? WHERE user_id = ?", amount, amount, at, userId);
        Db.insert("INSERT INTO deposit_txns(user_id, type, amount_cents, order_id, note, created_at) "
                + "VALUES(?,?,?,?,?,?)", userId, "HOLD", amount, orderId, "下单冻结保证金", at);
    }

    private static void unfreeze(long userId, long orderId, int amount, String at, String note) {
        Db.update("UPDATE deposit_accounts SET available_cents = available_cents + ?, "
                + "frozen_cents = frozen_cents - ?, updated_at = ? WHERE user_id = ?", amount, amount, at, userId);
        Db.insert("INSERT INTO deposit_txns(user_id, type, amount_cents, order_id, note, created_at) "
                + "VALUES(?,?,?,?,?,?)", userId, "UNFREEZE", amount, orderId, note, at);
    }

    private static void log(long orderId, String from, String to, long actor, String note, String at) {
        Db.insert("INSERT INTO order_logs(order_id, from_status, to_status, actor_id, note, created_at) "
                + "VALUES(?,?,?,?,?,?)", orderId, from, to, actor, note, at);
    }

    private static void block(long itemId, LocalDate start, LocalDate end, String kind, Long orderId, String note) {
        Db.insert("INSERT INTO availability_blocks(item_id, start_date, end_date, kind, order_id, note) "
                + "VALUES(?,?,?,?,?,?)", itemId, Dates.format(start), Dates.format(end), kind, orderId, note);
    }

    private static void credit(long userId, int delta, String reason, Long refOrderId, String at) {
        Db.insert("INSERT INTO credit_events(user_id, delta, reason, ref_order_id, created_at) VALUES(?,?,?,?,?)",
                userId, delta, reason, refOrderId, at);
    }

    private static void photo(long orderId, String stage, long uploaderId, String image, String accessory) {
        BufferedImage img = seedImage(image);
        if (img != null) {
            PhotoService.saveOrderImage(orderId, stage, uploaderId, img, accessory);
        }
    }

    private static void itemPhoto(long itemId, String image, int sortNo) {
        BufferedImage img = seedImage(image);
        if (img != null) {
            PhotoService.saveItemImage(itemId, img, sortNo);
        }
    }

    private static void flaws(long itemId, String note) {
        Db.update("UPDATE items SET flaws_note = ? WHERE id = ?", note, itemId);
    }

    private static void purchase(long itemId, int cents, String date, int maintainPerYear) {
        String createdAt = date.isEmpty() ? null : date + " 10:00:00";
        Db.update("UPDATE items SET purchase_cents = ?, purchased_at = ?, maintain_cents = ?, "
                        + "created_at = COALESCE(?, created_at) WHERE id = ?",
                cents, date, maintainPerYear, createdAt, itemId);
    }

    private static BufferedImage seedImage(String name) {
        try (InputStream in = Seeder.class.getResourceAsStream("/seed/" + name)) {
            return in == null ? null : ImageIO.read(in);
        } catch (Exception ex) {
            return null;
        }
    }
}
