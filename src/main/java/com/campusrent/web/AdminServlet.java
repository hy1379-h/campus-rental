package com.campusrent.web;

import com.campusrent.model.Claim;
import com.campusrent.model.DepositEntry;
import com.campusrent.model.Dispute;
import com.campusrent.model.OrderPhoto;
import com.campusrent.model.User;
import com.campusrent.repo.DepositRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.repo.PhotoRepo;
import com.campusrent.service.BookingService;
import com.campusrent.service.StatsService;
import com.campusrent.util.Audit;
import com.campusrent.util.Csv;
import com.campusrent.util.Dates;
import com.campusrent.util.Web;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class AdminServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!Web.isAdmin(req)) {
            resp.sendError(403);
            return;
        }
        String path = req.getServletPath();
        if ("/admin/export".equals(path)) {
            export(req, resp);
            return;
        }
        if ("/admin/claims".equals(path)) {
            List<Claim> claims = OrderRepo.listClaims(null);
            List<Dispute> disputes = OrderRepo.listDisputes(null);
            Map<Long, Map<String, List<OrderPhoto>>> photoMap = new HashMap<Long, Map<String, List<OrderPhoto>>>();
            for (Claim c : claims) {
                photoMap.put(c.getOrderId(), stagesOf(c.getOrderId()));
            }
            for (Dispute d : disputes) {
                photoMap.put(d.getOrderId(), stagesOf(d.getOrderId()));
            }
            req.setAttribute("photoMap", photoMap);
            req.setAttribute("claims", claims);
            req.setAttribute("disputes", disputes);
            req.setAttribute("openClaims", OrderRepo.listClaims("OPEN").size());
            req.setAttribute("openDisputes", OrderRepo.listDisputes("OPEN").size());
            req.setAttribute("debts", OrderRepo.listDebts("OPEN"));
            Web.forward(req, resp, "/WEB-INF/views/claims.jsp");
            return;
        }

        req.setAttribute("stats", StatsService.overview());
        req.setAttribute("categoryStats", StatsService.categoryStats());
        req.setAttribute("topItems", StatsService.topItems(5));
        req.setAttribute("recentOrders", OrderRepo.listAll(8));
        req.setAttribute("openClaims", OrderRepo.listClaims("OPEN"));
        req.setAttribute("openDisputes", OrderRepo.listDisputes("OPEN"));
        req.setAttribute("openDebts", OrderRepo.listDebts("OPEN"));
        Web.forward(req, resp, "/WEB-INF/views/dashboard.jsp");
    }

    private void export(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String type = Web.param(req, "type");
        try {
            if ("accounts".equals(type)) {
                List<String[]> rows = new ArrayList<String[]>();
                for (Object[] r : DepositRepo.accountsSummary()) {
                    rows.add(new String[]{
                            String.valueOf(r[0]), String.valueOf(r[1]),
                            Csv.yuan((Integer) r[2]), Csv.yuan((Integer) r[3]),
                            Csv.yuan((Integer) r[4]), Csv.yuan((Integer) r[5])
                    });
                }
                Csv.write(resp, "deposit-accounts-" + Dates.today() + ".csv",
                        new String[]{"姓名", "账号", "可用余额", "冻结中", "累计入账", "累计支出"}, rows);
                Audit.log(req, "ADMIN_EXPORT", "DEPOSIT_ACCOUNT", null, "导出保证金账户 " + rows.size() + " 条");
            } else {
                Map<Long, String> names = new HashMap<Long, String>();
                List<String[]> rows = new ArrayList<String[]>();
                for (DepositEntry t : DepositRepo.allTxns(5000)) {
                    String name = names.get(t.getUserId());
                    if (name == null) {
                        name = DepositRepo.userNameOf(t.getUserId());
                        names.put(t.getUserId(), name);
                    }
                    rows.add(new String[]{
                            String.valueOf(t.getId()), name, t.getTypeText(),
                            Csv.yuan(t.getAmountCents()),
                            t.getOrderId() == null ? "" : ("#" + t.getOrderId()),
                            t.getNote(), t.getCreatedAt()
                    });
                }
                Csv.write(resp, "deposit-txns-" + Dates.today() + ".csv",
                        new String[]{"流水号", "用户", "类型", "金额(元)", "关联订单", "说明", "时间"}, rows);
                Audit.log(req, "ADMIN_EXPORT", "DEPOSIT_TXN", null, "导出保证金流水 " + rows.size() + " 条");
            }
        } catch (Exception ex) {
            resp.sendError(500, "导出失败");
        }
    }

    private Map<String, List<OrderPhoto>> stagesOf(long orderId) {
        Map<String, List<OrderPhoto>> m = new HashMap<String, List<OrderPhoto>>();
        m.put(OrderPhoto.STAGE_HANDOVER, PhotoRepo.byOrderAndStage(orderId, OrderPhoto.STAGE_HANDOVER));
        m.put(OrderPhoto.STAGE_PICKUP, PhotoRepo.byOrderAndStage(orderId, OrderPhoto.STAGE_PICKUP));
        m.put(OrderPhoto.STAGE_RETURN, PhotoRepo.byOrderAndStage(orderId, OrderPhoto.STAGE_RETURN));
        m.put(OrderPhoto.STAGE_RECEIVE, PhotoRepo.byOrderAndStage(orderId, OrderPhoto.STAGE_RECEIVE));
        return m;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!Web.isAdmin(req)) {
            resp.sendError(403);
            return;
        }
        String path = req.getServletPath();
        User me = Web.currentUser(req);
        try {
            if ("/admin/dispute/resolve".equals(path)) {
                long disputeId = Web.longParam(req, "disputeId", 0);
                boolean uphold = "uphold".equals(Web.param(req, "decision"));
                BookingService.resolveDispute(disputeId, me.getId(), uphold, Web.param(req, "note"));
                Audit.log(req, "ADMIN_DISPUTE_RESOLVE", "DISPUTE", disputeId,
                        (uphold ? "判定申诉成立" : "驳回申诉") + "，备注：" + Web.param(req, "note"));
                Web.flash(req.getSession(), "success",
                        uphold ? "已判定申诉成立，订单取消并全额退还押金。" : "已驳回申诉，订单继续履约。");
            } else {
                long claimId = Web.longParam(req, "claimId", 0);
                boolean approve = "approve".equals(Web.param(req, "decision"));
                BookingService.resolveClaim(claimId, me.getId(), approve,
                        Web.param(req, "note"), Web.param(req, "method"));
                Audit.log(req, "ADMIN_CLAIM_RESOLVE", "CLAIM", claimId,
                        (approve ? "裁定赔付" : "驳回理赔") + "，方式：" + Web.param(req, "method")
                                + "，备注：" + Web.param(req, "note"));
                Web.flash(req.getSession(), "success",
                        approve ? "已裁定赔付，押金已结算，差额已转追偿。" : "已驳回理赔，押金全额退还。");
            }
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, req.getParameter("back") == null ? "/admin/claims" : req.getParameter("back"));
    }
}
