package com.campusrent.web;

import com.campusrent.model.DepositAccount;
import com.campusrent.model.DepositEntry;
import com.campusrent.repo.DepositRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.service.BookingService;
import com.campusrent.util.Audit;
import com.campusrent.util.Csv;
import com.campusrent.util.Dates;
import com.campusrent.util.Dicts;
import com.campusrent.util.Web;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class WalletServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/wallet/export".equals(req.getServletPath())) {
            export(req, resp);
            return;
        }
        long uid = Web.uid(req);
        DepositAccount account = DepositRepo.find(uid);
        if (account == null) {
            account = new DepositAccount(uid, 0, 0, 0, 0, 0);
        }
        req.setAttribute("account", account);
        req.setAttribute("creditInfo", com.campusrent.service.CreditPolicy.assess(uid));
        req.setAttribute("tier", com.campusrent.service.CreditPolicy.assess(uid).tier);
        req.setAttribute("txns", DepositRepo.txnsOfUser(uid, 60));
        req.setAttribute("debts", OrderRepo.debtsByUser(uid));
        Web.forward(req, resp, "/WEB-INF/views/wallet.jsp");
    }

    private void export(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long uid = Web.uid(req);
        List<String[]> rows = new ArrayList<String[]>();
        for (DepositEntry t : DepositRepo.txnsOfUser(uid, 5000)) {
            rows.add(new String[]{
                    String.valueOf(t.getId()),
                    t.getTypeText(),
                    Csv.yuan(t.getAmountCents()),
                    t.getOrderId() == null ? "" : ("#" + t.getOrderId()),
                    t.getNote(),
                    t.getCreatedAt()
            });
        }
        try {
            Csv.write(resp, "deposit-" + Dates.today() + ".csv",
                    new String[]{"流水号", "类型", "金额(元)", "关联订单", "说明", "时间"}, rows);
            Audit.log(req, "WALLET_EXPORT", "DEPOSIT_TXN", null, "导出本人保证金流水 " + rows.size() + " 条");
        } catch (Exception ex) {
            resp.sendError(500, "导出失败");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long uid = Web.uid(req);
        String path = req.getServletPath();
        int amount = Dicts.toCents(Web.param(req, "amount"));
        try {
            if ("/wallet/withdraw".equals(path)) {
                BookingService.withdraw(uid, amount, Web.param(req, "method"));
                Audit.log(req, "WALLET_WITHDRAW", "USER", uid,
                        "申请提现 " + Dicts.yuan(amount) + "，方式：" + Web.param(req, "method"));
                Web.flash(req.getSession(), "success", "提现申请已登记，款项将按线下约定退回。");
            } else {
                BookingService.topUp(uid, amount, Web.param(req, "method"), Web.param(req, "txn"));
                Audit.log(req, "WALLET_TOPUP", "USER", uid,
                        "保证金充值 " + Dicts.yuan(amount) + "，方式：" + Web.param(req, "method")
                                + "，流水：" + Web.param(req, "txn"));
                Web.flash(req.getSession(), "success", "充值已登记，保证金余额已更新。");
            }
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/wallet");
    }
}
