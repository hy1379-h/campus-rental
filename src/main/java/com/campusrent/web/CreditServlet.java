package com.campusrent.web;

import com.campusrent.model.DepositAccount;
import com.campusrent.model.Order;
import com.campusrent.model.User;
import com.campusrent.repo.DepositRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.repo.UserRepo;
import com.campusrent.service.BookingService;
import com.campusrent.service.CreditPolicy;
import com.campusrent.util.Pinyin;
import com.campusrent.util.Web;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class CreditServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User me = Web.currentUser(req);
        if (me != null && me.isAdmin()) {
            adminView(req, resp);
            return;
        }
        long uid = Web.uid(req);
        User user = UserRepo.findById(uid);
        CreditPolicy.Assessment credit = CreditPolicy.assess(uid);
        req.setAttribute("user", user);
        req.setAttribute("events", UserRepo.creditEvents(uid));
        req.setAttribute("minCredit", BookingService.MIN_CREDIT);
        req.setAttribute("creditInfo", credit);
        req.setAttribute("tier", credit.tier);
        req.setAttribute("tiers", CreditPolicy.TIERS);
        Web.forward(req, resp, "/WEB-INF/views/credit.jsp");
    }

    private void listUsers(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = Web.param(req, "q");
        String letter = Web.param(req, "letter").toUpperCase();
        String sort = Web.param(req, "sort");
        if (sort.isEmpty()) {
            sort = "credit";
        }

        List<Map<String, Object>> all = UserRepo.listWithStats();
        List<Map<String, Object>> users = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> u : all) {
            String name = String.valueOf(u.get("realName"));
            String initial = String.valueOf(u.get("initial"));
            String no = String.valueOf(u.get("studentNo"));
            String username = String.valueOf(u.get("username"));

            if (Pinyin.isLetter(letter) && !letter.equals(initial)) {
                continue;
            }
            if (!keyword.isEmpty()) {
                boolean hit = name.contains(keyword)
                        || no.contains(keyword)
                        || username.toLowerCase().contains(keyword.toLowerCase());
                if (!hit) {
                    continue;
                }
            }
            users.add(u);
        }
        sortUsers(users, sort);

        Map<String, Integer> letterCounts = new LinkedHashMap<String, Integer>();
        for (char c = 'A'; c <= 'Z'; c++) {
            letterCounts.put(String.valueOf(c), 0);
        }
        letterCounts.put("#", 0);
        for (Map<String, Object> u : all) {
            String initial = String.valueOf(u.get("initial"));
            Integer old = letterCounts.get(initial);
            letterCounts.put(initial, old == null ? 1 : old + 1);
        }

        List<String> letters = new ArrayList<String>();
        for (char c = 'A'; c <= 'Z'; c++) {
            letters.add(String.valueOf(c));
        }
        letters.add("#");

        req.setAttribute("letters", letters);
        req.setAttribute("users", users);
        req.setAttribute("total", all.size());
        req.setAttribute("keyword", keyword);
        req.setAttribute("letter", Pinyin.isLetter(letter) ? letter : "");
        req.setAttribute("sort", sort);
        req.setAttribute("letterCounts", letterCounts);
        Web.forward(req, resp, "/WEB-INF/views/credit-users.jsp");
    }

    private void sortUsers(List<Map<String, Object>> users, final String sort) {
        Collections.sort(users, new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                if ("name".equals(sort)) {
                    int c = String.valueOf(a.get("initial")).compareTo(String.valueOf(b.get("initial")));
                    return c != 0 ? c : String.valueOf(a.get("realName")).compareTo(String.valueOf(b.get("realName")));
                }
                if ("newest".equals(sort)) {
                    return String.valueOf(b.get("createdAt")).compareTo(String.valueOf(a.get("createdAt")));
                }
                if ("orders".equals(sort)) {
                    int oa = num(a.get("rentCount")) + num(a.get("lendCount"));
                    int ob = num(b.get("rentCount")) + num(b.get("lendCount"));
                    return ob - oa;
                }
                if ("active".equals(sort)) {
                    return num(b.get("activeCount")) - num(a.get("activeCount"));
                }

                int c = num(b.get("creditScore")) - num(a.get("creditScore"));
                return c != 0 ? c : String.valueOf(a.get("id")).compareTo(String.valueOf(b.get("id")));
            }
        });
    }

    private int num(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private void adminView(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long uid = Web.longParam(req, "uid", 0);
        if (uid <= 0) {
            listUsers(req, resp);
            return;
        }
        User target = UserRepo.findById(uid);
        if (target == null) {
            resp.sendError(404);
            return;
        }
        DepositAccount account = DepositRepo.find(uid);
        if (account == null) {
            account = new DepositAccount(uid, 0, 0, 0, 0, 0);
        }
        List<Order> asRenter = OrderRepo.listByRenter(uid);
        List<Order> asOwner = OrderRepo.listByOwner(uid);

        int active = 0;
        int completed = 0;
        int overdue = 0;
        int cancelled = 0;
        for (Order o : asRenter) {
            if (o.isActive()) {
                active++;
            }
            if (o.isCompleted()) {
                completed++;
            }
            if (o.isOverdue()) {
                overdue++;
            }
            if (o.isCancelled()) {
                cancelled++;
            }
        }

        CreditPolicy.Assessment credit = CreditPolicy.assess(uid);
        req.setAttribute("target", target);
        req.setAttribute("account", account);
        req.setAttribute("events", UserRepo.creditEvents(uid));
        req.setAttribute("asRenter", asRenter);
        req.setAttribute("asOwner", asOwner);
        req.setAttribute("activeCount", active);
        req.setAttribute("completedCount", completed);
        req.setAttribute("overdueCount", overdue);
        req.setAttribute("cancelledCount", cancelled);
        req.setAttribute("minCredit", BookingService.MIN_CREDIT);
        req.setAttribute("creditInfo", credit);
        req.setAttribute("tier", credit.tier);
        req.setAttribute("tiers", CreditPolicy.TIERS);
        Web.forward(req, resp, "/WEB-INF/views/credit-user.jsp");
    }
}
