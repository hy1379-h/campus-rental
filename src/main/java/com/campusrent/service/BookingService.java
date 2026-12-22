package com.campusrent.service;

import com.campusrent.db.Db;
import com.campusrent.model.Claim;
import com.campusrent.model.Dispute;
import com.campusrent.model.Item;
import com.campusrent.model.Order;
import com.campusrent.model.OrderPhoto;
import com.campusrent.model.User;
import com.campusrent.repo.DepositRepo;
import com.campusrent.repo.ItemRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.repo.PhotoRepo;
import com.campusrent.repo.UserRepo;
import com.campusrent.util.Dates;
import com.campusrent.util.Dicts;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class BookingService {

    private BookingService() {
    }

    public static class BizException extends RuntimeException {
        public BizException(String message) {
            super(message);
        }
    }

    private static final ConcurrentHashMap<Long, Object> ITEM_LOCKS = new ConcurrentHashMap<Long, Object>();

    private static Object lockOf(long itemId) {
        return ITEM_LOCKS.computeIfAbsent(itemId, k -> new Object());
    }

    public static final int MIN_CREDIT = 60;

    public static void topUp(long userId, int amount, String method, String txn) {
        if (amount <= 0) {
            throw new BizException("充值金额必须大于 0");
        }
        if (amount > 2000000) {
            throw new BizException("单次充值不能超过 ¥20,000");
        }
        final String m = method == null || method.isEmpty() ? "WECHAT" : method;
        final String t = txn == null ? "" : txn.trim();
        Db.inTx(conn -> {
            DepositRepo.deposit(conn, userId, amount, m, t);
            return null;
        });
    }

    public static void withdraw(long userId, int amount, String method) {
        if (amount <= 0) {
            throw new BizException("提现金额必须大于 0");
        }
        final String m = method == null || method.isEmpty() ? "WECHAT" : method;
        Db.inTx(conn -> {
            DepositRepo.withdraw(conn, userId, amount, m);
            return null;
        });
    }

    public static long create(long renterId, long itemId, LocalDate start, LocalDate end) {
        Item item = ItemRepo.findById(itemId);
        if (item == null) {
            throw new BizException("物品不存在");
        }
        if (item.getOwnerId() == renterId) {
            throw new BizException("不能租借自己发布的物品");
        }
        if (!item.isOnShelf()) {
            throw new BizException("该物品当前不可租（可能已下架或审核中）");
        }
        if (start == null || end == null) {
            throw new BizException("请选择起租和归还日期");
        }
        LocalDate today = LocalDate.now();
        if (start.isBefore(today)) {
            throw new BizException("起租日期不能早于今天");
        }
        if (end.isBefore(start)) {
            throw new BizException("归还日期不能早于起租日期");
        }
        int days = (int) ChronoUnit.DAYS.between(start, end) + 1;
        if (days < item.getMinDays()) {
            throw new BizException("该物品最少租 " + item.getMinDays() + " 天");
        }
        if (days > item.getMaxDays()) {
            throw new BizException("该物品最长只能租 " + item.getMaxDays() + " 天");
        }
        if (start.isAfter(today.plusDays(item.getAdvanceDays()))) {
            throw new BizException("最多只能提前 " + item.getAdvanceDays() + " 天预约");
        }

        User renter = UserRepo.findById(renterId);
        if (renter == null) {
            throw new BizException("请先登录");
        }
        if (renter.getCreditScore() < MIN_CREDIT) {
            throw new BizException("信用分低于 " + MIN_CREDIT + " 分，暂时无法下单");
        }

        CreditPolicy.Assessment credit = CreditPolicy.assess(renterId);
        final int creditUse = CreditPolicy.creditForOrder(credit, item.getDepositCents());
        final int hold = item.getDepositCents() - creditUse;
        final int rent = item.getPricePerDayCents() * days;

        synchronized (lockOf(itemId)) {
            long newOrderId = Db.inTx(conn -> {
                if (hasConflict(conn, itemId, start, end)) {
                    throw new BizException("该时段已被预订，请换一个日期");
                }
                String orderNo = "R" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                        + (int) (Math.random() * 90 + 10);
                long orderId = insert(conn,
                        "INSERT INTO orders(order_no, item_id, renter_id, owner_id, start_date, end_date, days, "
                      + "rent_cents, deposit_cents, deposit_frozen, credit_used_cents, deposit_status, status, "
                      + "created_at, updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        orderNo, itemId, renterId, item.getOwnerId(), Dates.format(start), Dates.format(end),
                        days, rent, item.getDepositCents(), hold, creditUse,
                        creditUse >= item.getDepositCents() ? "RELEASED" : "FROZEN",
                        "PENDING_OWNER", Dates.now(), Dates.now());

                if (hold > 0) {
                    DepositRepo.hold(conn, renterId, orderId, hold, "订单 " + orderNo + " 冻结保证金");
                }
                DepositRepo.useCredit(conn, renterId, creditUse);

                insert(conn, "INSERT INTO availability_blocks(item_id, start_date, end_date, kind, order_id, note) "
                        + "VALUES(?,?,?,?,?,?)", itemId, Dates.format(start), Dates.format(end),
                        "RENTED", orderId, "订单 " + orderNo);

                if (creditUse > 0 && hold == 0) {
                    log(conn, orderId, null, "PENDING_OWNER", renterId,
                            "提交租借申请；授信全额抵扣 " + Dicts.yuan(creditUse) + "，本单免冻结");
                } else if (creditUse > 0) {
                    log(conn, orderId, null, "PENDING_OWNER", renterId,
                            "提交租借申请，已冻结保证金 " + Dicts.yuan(hold)
                            + "，授信抵扣 " + Dicts.yuan(creditUse));
                } else {
                    log(conn, orderId, null, "PENDING_OWNER", renterId,
                            "提交租借申请，已冻结保证金 " + Dicts.yuan(hold));
                }
                return orderId;
            });
            com.campusrent.repo.EventRepo.track(renterId, "RENT", itemId, item.getCategory(), null, 0);
            return newOrderId;
        }
    }

    private static boolean hasConflict(Connection conn, long itemId, LocalDate start, LocalDate end)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM availability_blocks "
              + "WHERE item_id = ? AND start_date <= ? AND end_date >= ?")) {
            ps.setLong(1, itemId);
            ps.setString(2, Dates.format(end));
            ps.setString(3, Dates.format(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public static void confirm(long orderId, long actorId) {
        Order o = mustFind(orderId);
        require(o.getOwnerId() == actorId, "只有物品主人可以确认");
        require(o.isPendingOwner(), "当前状态不能确认");
        Db.inTx(conn -> {
            moveTo(conn, o, "PENDING_PICKUP", actorId, "主人确认出租，等待租客取件并上传到手照片");
            return null;
        });
    }

    public static void reject(long orderId, long actorId, String reason) {
        Order o = mustFind(orderId);
        require(o.getOwnerId() == actorId, "只有物品主人可以拒绝");
        require(o.isPendingOwner(), "当前状态不能拒绝");
        Db.inTx(conn -> {
            cancelOrder(conn, o, actorId, "主人拒绝：" + (reason.isEmpty() ? "时间不合适" : reason));
            return null;
        });
    }

    public static void cancelByRenter(long orderId, long actorId) {
        Order o = mustFind(orderId);
        require(o.getRenterId() == actorId, "只有租客可以取消");
        require(o.isPendingOwner() || o.isPendingPickup(), "当前状态不能取消");
        require(OrderRepo.findOpenDispute(orderId) == null, "有未处理的申诉，暂时不能取消");
        boolean wasConfirmed = o.isPendingPickup();
        Db.inTx(conn -> {
            cancelOrder(conn, o, actorId, wasConfirmed ? "取件前取消" : "撤回申请");
            if (wasConfirmed) {
                UserRepo.changeCredit(conn, actorId, -10, "确认后取消租借（爽约）", o.getId());
            }
            return null;
        });
    }

    public static void pickup(long orderId, long actorId, List<String> accessoryNames) {
        Order o = mustFind(orderId);
        require(o.getRenterId() == actorId, "只有租客可以确认取件");
        require(o.isPendingPickup(), "当前状态不能取件");
        require(OrderRepo.findOpenDispute(orderId) == null, "有未处理的申诉，请等待仲裁结果");
        require(PhotoRepo.count(orderId, OrderPhoto.STAGE_PICKUP) > 0, "请先上传「到手照片」再确认取件");
        require(PhotoRepo.count(orderId, OrderPhoto.STAGE_HANDOVER) > 0,
                "主人还没有上传「出手照片」，请提醒主人先拍照，避免日后说不清");

        String handover = accessoryNames == null || accessoryNames.isEmpty()
                ? "无配件" : String.join("、", accessoryNames);
        Db.inTx(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE orders SET handover_json = ? WHERE id = ?")) {
                ps.setString(1, handover);
                ps.setLong(2, orderId);
                ps.executeUpdate();
            }
            moveTo(conn, o, "IN_USE", actorId, "取件完成（已留出手/到手照片），已确认配件：" + handover);
            return null;
        });
    }

    public static void returnItem(long orderId, long actorId) {
        Order o = mustFind(orderId);
        require(o.getRenterId() == actorId, "只有租客可以发起归还");
        require(o.isInUse() || o.isOverdue(), "当前状态不能归还");
        require(PhotoRepo.countByUploader(orderId, OrderPhoto.STAGE_RETURN, actorId) > 0,
                "请先上传「交还照片」再发起归还");
        Db.inTx(conn -> {
            moveTo(conn, o, "PENDING_ACCEPT", actorId, "租客已归还并上传交还照片，等待主人验收");
            return null;
        });
    }

    public static void accept(long orderId, long actorId) {
        Order o = mustFind(orderId);
        require(o.getOwnerId() == actorId, "只有物品主人可以验收");
        require(o.isPendingAccept(), "当前状态不能验收");
        require(PhotoRepo.countByUploader(orderId, OrderPhoto.STAGE_RECEIVE, actorId) > 0,
                "请先上传「收回照片」再验收，这是退保证金的依据");

        Db.inTx(conn -> {
            if (o.getDepositFrozen() > 0) {
                DepositRepo.unfreeze(conn, o.getRenterId(), o.getId(), o.getDepositFrozen(),
                        "验收合格，解冻保证金");
            }
            DepositRepo.releaseCredit(conn, o.getRenterId(), o.getCreditUsedCents());
            exec(conn, "UPDATE orders SET deposit_status = 'RELEASED' WHERE id = ?", orderId);
            moveTo(conn, o, "COMPLETED", actorId, "验收通过，保证金已解冻");
            UserRepo.changeCredit(conn, o.getRenterId(), 2, "按时归还，信用加分", o.getId());
            exec(conn, "UPDATE items SET rent_count = rent_count + 1 WHERE id = ?", o.getItemId());
            return null;
        });
    }

    public static long raiseClaim(long orderId, long actorId, String type, int amountCents, String reason) {
        Order o = mustFind(orderId);
        require(o.getOwnerId() == actorId, "只有物品主人可以发起理赔");
        require(o.isPendingAccept(), "只有在待验收状态才能发起理赔");
        require(amountCents > 0, "理赔金额必须大于 0");
        require(!reason.isEmpty(), "请填写损坏或丢失的情况说明");
        require(PhotoRepo.count(orderId, OrderPhoto.STAGE_RECEIVE) > 0,
                "请先在订单页上传「收回照片」作为证据");
        String claimType = "LOST".equals(type) ? "LOST" : "DAMAGE";
        if ("DAMAGE".equals(claimType)) {
            require(o.getDepositFrozen() > 0, "本单为免押单，损坏赔偿需走协商或申诉");
            require(amountCents <= o.getDepositFrozen(),
                    "损坏赔偿不能超过本单冻结的保证金 " + Dicts.yuan(o.getDepositFrozen()));
        }
        return Db.inTx(conn -> {
            long claimId = insert(conn, "INSERT INTO claims(order_id, claimant_id, type, reason, amount_cents, "
                    + "recovered_cents, status, created_at) VALUES(?,?,?,?,?,0,?,?)",
                    orderId, actorId, claimType, reason, amountCents, "OPEN", Dates.now());
            moveTo(conn, o, "CLAIMING", actorId,
                    "发起" + Dicts.claimTypeText(claimType) + "理赔：" + reason
                    + "，主张 " + Dicts.yuan(amountCents));
            return claimId;
        });
    }

    public static void resolveClaim(long claimId, long adminId, boolean approve, String note, String payMethod) {
        Claim claim = OrderRepo.findClaim(claimId);
        require(claim != null, "理赔单不存在");
        require(claim.isOpen(), "该理赔单已处理");
        Order o = mustFind(claim.getOrderId());
        require(o.isClaiming(), "订单状态异常，无法处理理赔");

        Db.inTx(conn -> {
            int frozen = o.getDepositFrozen();
            if (approve) {
                int recovered = Math.min(claim.getAmountCents(), frozen);
                int remainder = frozen - recovered;
                int shortfall = claim.getAmountCents() - recovered;

                if (recovered > 0) {
                    DepositRepo.deduct(conn, o.getRenterId(), o.getId(), recovered,
                            "理赔成立，扣除保证金：" + claim.getReason());
                    DepositRepo.compensate(conn, o.getOwnerId(), o.getId(), recovered,
                            "理赔赔付：订单 " + o.getOrderNo() + "，" + claim.getReason());
                }
                if (remainder > 0) {
                    DepositRepo.unfreeze(conn, o.getRenterId(), o.getId(), remainder, "理赔后剩余保证金解冻");
                }
                if (shortfall > 0) {
                    insert(conn, "INSERT INTO debts(order_id, user_id, amount_cents, status, note, created_at) "
                            + "VALUES(?,?,?,?,?,?)", o.getId(), o.getRenterId(), shortfall, "OPEN",
                            "赔偿超出保证金的部分，需补缴", Dates.now());
                }
                exec(conn, "UPDATE orders SET deposit_status = ? WHERE id = ?",
                        recovered > 0 ? "DEDUCTED" : "RELEASED", o.getId());
                exec(conn, "UPDATE claims SET status = 'APPROVED', recovered_cents = ?, resolution = ?, "
                        + "resolved_at = ? WHERE id = ?", recovered,
                        (note.isEmpty() ? "仲裁通过" : note)
                        + (recovered > 0 ? "；已赔付主人 " + Dicts.yuan(recovered) : "")
                        + (shortfall > 0 ? "；差额 " + Dicts.yuan(shortfall) + " 已生成追偿单" : ""),
                        Dates.now(), claimId);
                UserRepo.changeCredit(conn, o.getRenterId(), claim.isLost() ? -25 : -15,
                        claim.isLost() ? "丢失物品，理赔成立" : "损坏物品，理赔成立", o.getId());
                if (claim.isLost()) {
                    exec(conn, "UPDATE items SET status = 'AUDITING' WHERE id = ?", o.getItemId());
                }
            } else {
                if (frozen > 0) {
                    DepositRepo.unfreeze(conn, o.getRenterId(), o.getId(), frozen, "理赔驳回，保证金全额解冻");
                    exec(conn, "UPDATE orders SET deposit_status = 'RELEASED' WHERE id = ?", o.getId());
                }
                exec(conn, "UPDATE claims SET status = 'REJECTED', resolution = ?, resolved_at = ? WHERE id = ?",
                        note.isEmpty() ? "证据不足，驳回" : note, Dates.now(), claimId);
            }
            moveTo(conn, o, "COMPLETED", adminId, approve ? "理赔处理完成，保证金已结算" : "理赔驳回，保证金已解冻");
            DepositRepo.releaseCredit(conn, o.getRenterId(), o.getCreditUsedCents());
            return null;
        });
    }

    public static long raiseDispute(long orderId, long renterId, String reason, String evidence) {
        Order o = mustFind(orderId);
        require(o.getRenterId() == renterId, "只有租客可以发起申诉");
        require(o.isPendingPickup() || o.isInUse() || o.isOverdue(), "当前状态不能发起描述不符申诉");
        require(!reason.isEmpty(), "请说明哪里与描述不符");
        require(OrderRepo.findOpenDispute(orderId) == null, "该订单已有一条待处理申诉");
        return Db.inTx(conn -> {
            long id = insert(conn, "INSERT INTO disputes(order_id, renter_id, reason, evidence, status, created_at) "
                    + "VALUES(?,?,?,?,?,?)", orderId, renterId, reason,
                    evidence == null ? "" : evidence, "OPEN", Dates.now());
            log(conn, orderId, o.getStatus(), o.getStatus(), renterId, "发起「与描述不符」申诉：" + reason);
            return id;
        });
    }

    public static void resolveDispute(long disputeId, long adminId, boolean uphold, String note) {
        Dispute d = OrderRepo.findDispute(disputeId);
        require(d != null, "申诉单不存在");
        require(d.isOpen(), "该申诉已处理");
        Order o = mustFind(d.getOrderId());

        Db.inTx(conn -> {
            if (uphold) {
                cancelOrder(conn, o, adminId, "描述不符申诉成立，订单取消");
                exec(conn, "UPDATE disputes SET status = 'UPHELD', resolution = ?, resolved_at = ? WHERE id = ?",
                        note.isEmpty() ? "经核实，物品与描述不符" : note, Dates.now(), disputeId);
                UserRepo.changeCredit(conn, o.getOwnerId(), -10, "物品与描述不符，申诉成立", o.getId());
                exec(conn, "UPDATE items SET status = 'AUDITING' WHERE id = ?", o.getItemId());
            } else {
                exec(conn, "UPDATE disputes SET status = 'REJECTED', resolution = ?, resolved_at = ? WHERE id = ?",
                        note.isEmpty() ? "证据不足，驳回" : note, Dates.now(), disputeId);
                log(conn, o.getId(), o.getStatus(), o.getStatus(), adminId, "描述不符申诉被驳回，订单继续");
            }
            return null;
        });
    }

    public static void payDebt(long debtId, long renterId, String txnNo) {
        com.campusrent.model.Debt debt = OrderRepo.findDebt(debtId);
        require(debt != null, "追偿单不存在");
        require(debt.getUserId() == renterId, "只能由欠款人本人补缴");
        require(debt.isOpen(), "该追偿单已结清");
        String txn = txnNo == null ? "" : txnNo.trim();
        Db.inTx(conn -> {
            int updated = exec(conn, "UPDATE debts SET status = 'PAID', paid_at = ?, note = ? "
                    + "WHERE id = ? AND status = 'OPEN'",
                    Dates.now(), (debt.getNote() == null ? "" : debt.getNote())
                    + (txn.isEmpty() ? "" : "；补缴单号 " + txn), debtId);
            if (updated == 0) {
                throw new BizException("追偿单状态已变化，请刷新");
            }
            log(conn, debt.getOrderId(), "COMPLETED", "COMPLETED", renterId,
                    "补缴追偿款 " + Dicts.yuan(debt.getAmountCents()));
            return null;
        });
    }

    public static void markOverdue() {
        List<Order> list = Db.query("SELECT * FROM orders WHERE status = 'IN_USE' AND end_date < ?",
                rs -> new Order(Db.lng(rs, "id"), Db.str(rs, "order_no"), Db.lng(rs, "item_id"),
                        Db.lng(rs, "renter_id"), Db.lng(rs, "owner_id"),
                        Dates.parse(Db.str(rs, "start_date")), Dates.parse(Db.str(rs, "end_date")),
                        Db.intVal(rs, "days"), Db.intVal(rs, "rent_cents"), Db.intVal(rs, "deposit_cents"),
                        Db.intVal(rs, "deposit_frozen"), Db.str(rs, "deposit_status"), Db.str(rs, "status"),
                        Db.str(rs, "handover_json"), Dates.parseDateTime(Db.str(rs, "created_at"))),
                Dates.today());
        for (Order o : list) {
            try {
                Db.inTx(conn -> {
                    moveTo(conn, o, "OVERDUE", o.getRenterId(), "超过归还日期，自动标记超期");
                    UserRepo.changeCredit(conn, o.getRenterId(), -5, "租借超期", o.getId());
                    return null;
                });
            } catch (RuntimeException ignore) {

            }
        }
    }

    public static void review(long orderId, long fromUserId, int rating, String comment) {
        Order o = mustFind(orderId);
        require(o.isCompleted(), "订单完成后才能评价");
        require(fromUserId == o.getRenterId() || fromUserId == o.getOwnerId(), "无权评价该订单");
        require(rating >= 1 && rating <= 5, "评分需在 1-5 之间");
        boolean fromRenter = fromUserId == o.getRenterId();
        String targetType = fromRenter ? "ITEM" : "RENTER";
        long targetId = fromRenter ? o.getItemId() : o.getRenterId();
        require(OrderRepo.countReview(orderId, fromUserId, targetType) == 0, "你已经评价过了");

        Db.inTx(conn -> {
            insert(conn, "INSERT INTO reviews(order_id, from_user_id, target_type, target_id, rating, comment, created_at) "
                    + "VALUES(?,?,?,?,?,?,?)", orderId, fromUserId, targetType, targetId, rating,
                    comment == null ? "" : comment, Dates.now());
            if (fromRenter) {
                exec(conn, "UPDATE items SET rating_sum = rating_sum + 1 * ?, rating_count = rating_count + 1 WHERE id = ?",
                        rating, targetId);
            }
            return null;
        });
    }

    private static Order mustFind(long orderId) {
        Order o = OrderRepo.findById(orderId);
        if (o == null) {
            throw new BizException("订单不存在");
        }
        return o;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new BizException(message);
        }
    }

    private static void cancelOrder(Connection conn, Order o, long actorId, String note) throws SQLException {
        exec(conn, "DELETE FROM availability_blocks WHERE order_id = ?", o.getId());
        if (o.getDepositFrozen() > 0) {
            DepositRepo.unfreeze(conn, o.getRenterId(), o.getId(), o.getDepositFrozen(), "订单取消，保证金解冻");
            exec(conn, "UPDATE orders SET deposit_status = 'RELEASED' WHERE id = ?", o.getId());
        }
        DepositRepo.releaseCredit(conn, o.getRenterId(), o.getCreditUsedCents());
        moveTo(conn, o, "CANCELLED", actorId, note);
    }

    private static void moveTo(Connection conn, Order o, String toStatus, long actorId, String note)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE orders SET status = ?, updated_at = ? WHERE id = ? AND status = ?")) {
            ps.setString(1, toStatus);
            ps.setString(2, Dates.now());
            ps.setLong(3, o.getId());
            ps.setString(4, o.getStatus());
            if (ps.executeUpdate() == 0) {
                throw new BizException("订单状态已变化，请刷新后重试");
            }
        }
        log(conn, o.getId(), o.getStatus(), toStatus, actorId, note);
    }

    private static void log(Connection conn, long orderId, String from, String to, long actorId, String note)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO order_logs(order_id, from_status, to_status, actor_id, note, created_at) "
              + "VALUES(?,?,?,?,?,?)")) {
            ps.setLong(1, orderId);
            ps.setString(2, from);
            ps.setString(3, to);
            ps.setLong(4, actorId);
            ps.setString(5, note);
            ps.setString(6, Dates.now());
            ps.executeUpdate();
        }
    }

    private static int exec(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        }
    }

    private static long insert(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
