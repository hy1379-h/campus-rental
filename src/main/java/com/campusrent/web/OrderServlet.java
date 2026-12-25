package com.campusrent.web;

import com.campusrent.model.Order;
import com.campusrent.model.OrderPhoto;
import com.campusrent.model.User;
import com.campusrent.repo.DepositRepo;
import com.campusrent.repo.ItemRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.repo.PhotoRepo;
import com.campusrent.service.BookingService;
import com.campusrent.util.Audit;
import com.campusrent.util.Dates;
import com.campusrent.util.Dicts;
import com.campusrent.util.Web;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class OrderServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/orders".equals(path)) {
            orders(req, resp);
        } else if ("/order".equals(path)) {
            detail(req, resp);
        } else {
            resp.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/order/create".equals(path)) {
            create(req, resp);
        } else if ("/order/action".equals(path)) {
            action(req, resp);
        } else if ("/order/claim".equals(path)) {
            claim(req, resp);
        } else if ("/order/dispute".equals(path)) {
            dispute(req, resp);
        } else if ("/order/debt".equals(path)) {
            debt(req, resp);
        } else if ("/order/review".equals(path)) {
            review(req, resp);
        } else {
            resp.sendError(404);
        }
    }

    private void orders(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        BookingService.markOverdue();
        long uid = Web.uid(req);
        String tab = Web.param(req, "tab");
        List<Order> asRenter = OrderRepo.listByRenter(uid);
        List<Order> asOwner = OrderRepo.listByOwner(uid);
        req.setAttribute("asRenter", asRenter);
        req.setAttribute("asOwner", asOwner);
        req.setAttribute("tab", "owner".equals(tab) ? "owner" : "renter");
        req.setAttribute("renterCount", asRenter.size());
        req.setAttribute("ownerCount", asOwner.size());
        Web.forward(req, resp, "/WEB-INF/views/orders.jsp");
    }

    private void detail(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        BookingService.markOverdue();
        long id = Web.longParam(req, "id", 0);
        Order order = OrderRepo.findById(id);
        User me = Web.currentUser(req);
        if (order == null || me == null) {
            resp.sendError(404);
            return;
        }
        boolean isRenter = me.getId() == order.getRenterId();
        boolean isOwner = me.getId() == order.getOwnerId();
        if (!isRenter && !isOwner && !me.isAdmin()) {
            resp.sendError(403);
            return;
        }

        boolean canReview = order.isCompleted()
                && ((isRenter && OrderRepo.countReview(id, me.getId(), "ITEM") == 0)
                 || (isOwner && OrderRepo.countReview(id, me.getId(), "RENTER") == 0));

        req.setAttribute("order", order);
        req.setAttribute("logs", OrderRepo.logs(id));
        req.setAttribute("deposits", OrderRepo.deposits(id));
        req.setAttribute("depositBalance", OrderRepo.depositBalance(id));
        req.setAttribute("depositBalanceText", Dicts.yuan(OrderRepo.depositBalance(id)));
        req.setAttribute("claims", OrderRepo.claimsByOrder(id));
        req.setAttribute("disputes", OrderRepo.disputesByOrder(id));
        req.setAttribute("openDispute", OrderRepo.findOpenDispute(id));
        req.setAttribute("debts", OrderRepo.debtsByOrder(id));
        req.setAttribute("photos", PhotoRepo.byOrder(id));
        req.setAttribute("handoverPhotos", PhotoRepo.byOrderAndStage(id, OrderPhoto.STAGE_HANDOVER));
        req.setAttribute("pickupPhotos", PhotoRepo.byOrderAndStage(id, OrderPhoto.STAGE_PICKUP));
        req.setAttribute("returnPhotos", PhotoRepo.byOrderAndStage(id, OrderPhoto.STAGE_RETURN));
        req.setAttribute("receivePhotos", PhotoRepo.byOrderAndStage(id, OrderPhoto.STAGE_RECEIVE));
        req.setAttribute("account", DepositRepo.find(me.getId()));
        req.setAttribute("accessories", ItemRepo.accessories(order.getItemId()));
        req.setAttribute("item", ItemRepo.findById(order.getItemId()));
        req.setAttribute("isRenter", isRenter);
        req.setAttribute("isOwner", isOwner);
        req.setAttribute("canReview", canReview);
        req.setAttribute("reviewAs", isRenter ? "物品" : "租客");
        Web.forward(req, resp, "/WEB-INF/views/order.jsp");
    }

    private void create(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long itemId = Web.longParam(req, "itemId", 0);
        LocalDate start = Dates.parse(Web.param(req, "start"));
        LocalDate end = Dates.parse(Web.param(req, "end"));
        try {
            long orderId = BookingService.create(Web.uid(req), itemId, start, end);
            Audit.log(req, "ORDER_CREATE", "ORDER", orderId,
                    "物品 #" + itemId + "，租期 " + start + " 至 " + end);
            Web.flash(req.getSession(), "success", "下单成功，已为你锁住档期，等待主人确认。");
            Web.redirect(req, resp, "/order?id=" + orderId);
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
            Web.redirect(req, resp, "/item?id=" + itemId);
        }
    }

    private void action(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        String action = Web.param(req, "action");
        long uid = Web.uid(req);
        try {
            if ("confirm".equals(action)) {
                BookingService.confirm(id, uid);
                Audit.log(req, "ORDER_CONFIRM", "ORDER", id, "确认出租");
                Web.flash(req.getSession(), "success", "已确认出租，请等待租客取件。");
            } else if ("reject".equals(action)) {
                BookingService.reject(id, uid, Web.param(req, "reason"));
                Audit.log(req, "ORDER_REJECT", "ORDER", id, "拒绝申请，原因：" + Web.param(req, "reason"));
                Web.flash(req.getSession(), "warn", "已拒绝该租借申请，档期已释放。");
            } else if ("cancel".equals(action)) {
                BookingService.cancelByRenter(id, uid);
                Audit.log(req, "ORDER_CANCEL", "ORDER", id, "租客取消订单");
                Web.flash(req.getSession(), "warn", "已取消租借。");
                Web.redirect(req, resp, "/orders");
                return;
            } else if ("pickup".equals(action)) {
                String[] acc = req.getParameterValues("acc");
                List<String> names = acc == null ? Collections.<String>emptyList() : Arrays.asList(acc);
                BookingService.pickup(id, uid, names);
                Audit.log(req, "ORDER_PICKUP", "ORDER", id, "取件交接，确认配件 " + names.size() + " 件");
                Web.flash(req.getSession(), "success", "取件完成，已生成交接记录。");
            } else if ("return".equals(action)) {
                BookingService.returnItem(id, uid);
                Audit.log(req, "ORDER_RETURN", "ORDER", id, "租客发起归还");
                Web.flash(req.getSession(), "success", "已发起归还，等待主人验收。");
            } else if ("accept".equals(action)) {
                BookingService.accept(id, uid);
                Audit.log(req, "ORDER_ACCEPT", "ORDER", id, "主人验收通过，订单完成");
                Web.flash(req.getSession(), "success", "验收通过，押金已退还，订单完成。");
            } else {
                Web.flash(req.getSession(), "error", "未知操作");
            }
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + id);
    }

    private void claim(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        int amount = Dicts.toCents(Web.param(req, "amount"));
        try {
            BookingService.raiseClaim(id, Web.uid(req), Web.param(req, "type"), amount, Web.param(req, "reason"));
            Audit.log(req, "ORDER_CLAIM", "ORDER", id,
                    "发起理赔，类型：" + Web.param(req, "type") + "，金额：" + Dicts.yuan(Math.max(0, amount))
                            + "，原因：" + Web.param(req, "reason"));
            Web.flash(req.getSession(), "warn", "已发起理赔，等待管理员仲裁。");
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + id);
    }

    private void pay(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        Web.redirect(req, resp, "/wallet");
    }

    private void dispute(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        try {
            BookingService.raiseDispute(id, Web.uid(req), Web.param(req, "reason"), Web.param(req, "evidence"));
            Audit.log(req, "ORDER_DISPUTE", "ORDER", id, "发起申诉：" + Web.param(req, "reason"));
            Web.flash(req.getSession(), "warn", "申诉已提交，管理员会尽快仲裁。仲裁期间订单暂停流转。");
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + id);
    }

    private void debt(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        long debtId = Web.longParam(req, "debtId", 0);
        try {
            BookingService.payDebt(debtId, Web.uid(req), Web.param(req, "txn"));
            Audit.log(req, "ORDER_DEBT", "ORDER", id,
                    "补缴欠款 #" + debtId + "，流水：" + Web.param(req, "txn"));
            Web.flash(req.getSession(), "success", "追偿款已登记，欠款结清。");
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + id);
    }

    private void review(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        int rating = Web.intParam(req, "rating", 5);
        try {
            BookingService.review(id, Web.uid(req), rating, Web.param(req, "comment"));
            Audit.log(req, "ORDER_REVIEW", "ORDER", id, "提交评价，评分 " + rating + " 星");
            Web.flash(req.getSession(), "success", "评价已提交，谢谢反馈。");
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + id);
    }
}
