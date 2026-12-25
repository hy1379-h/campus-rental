package com.campusrent.web;

import com.campusrent.repo.AuditRepo;
import com.campusrent.util.Audit;
import com.campusrent.util.Csv;
import com.campusrent.util.Dates;
import com.campusrent.util.Web;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 管理员查看/导出用户操作日志。 */
public class AuditServlet extends HttpServlet {

    private static final int PAGE_SIZE = 20;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!Web.isAdmin(req)) {
            resp.sendError(403);
            return;
        }
        if ("/admin/logs/export".equals(req.getServletPath())) {
            export(req, resp);
            return;
        }
        String q = Web.param(req, "q");
        String action = Web.param(req, "action");
        String from = validDate(Web.param(req, "from"));
        String to = validDate(Web.param(req, "to"));
        String fromQ = from.isEmpty() ? "" : from + " 00:00:00";
        String toQ = to.isEmpty() ? "" : to + " 23:59:59";
        long total = AuditRepo.count(q, action, fromQ, toQ);
        int pages = (int) Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int pageNo = Web.intParam(req, "page", 1);
        if (pageNo < 1) {
            pageNo = 1;
        }
        if (pageNo > pages) {
            pageNo = pages;
        }
        List<Map<String, Object>> logs = AuditRepo.search(q, action, fromQ, toQ,
                PAGE_SIZE, (pageNo - 1) * PAGE_SIZE);
        req.setAttribute("logs", logs);
        req.setAttribute("total", total);
        req.setAttribute("pageNo", pageNo);
        req.setAttribute("pages", pages);
        req.setAttribute("q", q);
        req.setAttribute("action", action);
        req.setAttribute("from", from);
        req.setAttribute("to", to);
        req.setAttribute("actions", Audit.labels());
        req.setAttribute("query", buildQuery(q, action, from, to));

        req.setAttribute("exportQuery", buildQuery(q, action, from, to));
        Web.forward(req, resp, "/WEB-INF/views/audit-logs.jsp");
    }

    private void export(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String q = Web.param(req, "q");
        String action = Web.param(req, "action");
        String from = validDate(Web.param(req, "from"));
        String to = validDate(Web.param(req, "to"));
        String fromQ = from.isEmpty() ? "" : from + " 00:00:00";
        String toQ = to.isEmpty() ? "" : to + " 23:59:59";
        List<Map<String, Object>> logs = AuditRepo.search(q, action, fromQ, toQ, 5000, 0);
        List<String[]> rows = new ArrayList<String[]>();
        for (Map<String, Object> m : logs) {
            String target = String.valueOf(m.get("targetType") == null ? "" : m.get("targetType"));
            if (m.get("targetId") != null) {
                target = target + "#" + m.get("targetId");
            }
            rows.add(new String[]{
                    String.valueOf(m.get("createdAt")),
                    String.valueOf(m.get("actorName")),
                    String.valueOf(m.get("actorUsername")),
                    String.valueOf(m.get("actionLabel")),
                    String.valueOf(m.get("action")),
                    target,
                    String.valueOf(m.get("detail")),
                    String.valueOf(m.get("ip"))
            });
        }
        try {
            Audit.log(req, "LOG_EXPORT", "AUDIT", null, "导出操作日志 " + rows.size() + " 条");
            Csv.write(resp, "audit-logs-" + Dates.today() + ".csv",
                    new String[]{"时间", "操作人", "用户名", "操作", "动作代码", "对象", "详情", "IP"}, rows);
        } catch (Exception ex) {
            resp.sendError(500, "导出失败");
        }
    }

    private String validDate(String s) {
        return s != null && s.matches("\\d{4}-\\d{2}-\\d{2}") ? s : "";
    }

    private String buildQuery(String q, String action, String from, String to) {
        StringBuilder sb = new StringBuilder();
        if (!q.isEmpty()) {
            append(sb, "q", q);
        }
        if (!action.isEmpty()) {
            append(sb, "action", action);
        }
        if (!from.isEmpty()) {
            append(sb, "from", from);
        }
        if (!to.isEmpty()) {
            append(sb, "to", to);
        }
        return sb.toString();
    }

    private void append(StringBuilder sb, String key, String value) {
        try {
            sb.append(key).append('=').append(URLEncoder.encode(value, "UTF-8")).append('&');
        } catch (Exception ignore) {
        }
    }
}
