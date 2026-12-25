package com.campusrent.web;

import com.campusrent.model.User;
import com.campusrent.repo.UserRepo;
import com.campusrent.util.Audit;
import com.campusrent.util.Web;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/** 学生自助注册。 */
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (Web.currentUser(req) != null) {
            Web.redirect(req, resp, "/items");
            return;
        }
        Web.forward(req, resp, "/WEB-INF/views/register.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String username = Web.param(req, "username").toLowerCase();
        String realName = Web.param(req, "realName");
        String studentNo = Web.param(req, "studentNo");
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        String confirm = req.getParameter("confirmPassword") == null ? "" : req.getParameter("confirmPassword");

        Map<String, String> form = new LinkedHashMap<String, String>();
        form.put("username", username);
        form.put("realName", realName);
        form.put("studentNo", studentNo);

        String error = null;
        if (!username.matches("^[a-z0-9_]{3,20}$")) {
            error = "用户名需为 3–20 位小写字母、数字或下划线";
        } else if (UserRepo.usernameExists(username)) {
            error = "该用户名已被注册，换一个试试";
        } else if (realName.length() < 2 || realName.length() > 20) {
            error = "请填写真实姓名（2–20 个字）";
        } else if (!studentNo.matches("^\\d{13}$")) {
            error = "学号需为 13 位数字（例如 2023110100001）";
        } else if (UserRepo.studentNoExists(studentNo, 0L)) {
            error = "该学号已注册，如非本人操作请联系管理员";
        } else if (password.length() < 6 || password.length() > 32) {
            error = "密码长度需为 6–32 位";
        } else if (!password.equals(confirm)) {
            error = "两次输入的密码不一致";
        }
        if (error != null) {
            req.setAttribute("error", error);
            req.setAttribute("form", form);
            Web.forward(req, resp, "/WEB-INF/views/register.jsp");
            return;
        }

        try {
            User user = UserRepo.registerStudent(username, password, realName, studentNo);
            HttpSession session = req.getSession(true);
            session.setAttribute("currentUser", user);
            session.setMaxInactiveInterval(60 * 60 * 4);
            Audit.log(user, req, "REGISTER", "USER", user.getId(),
                    "注册新账号 " + username + "（" + realName + "）");
            Web.flash(session, "success", "注册成功，欢迎你，" + realName + "！");
            Web.redirect(req, resp, "/items");
        } catch (Exception ex) {
            req.setAttribute("error", "注册失败：" + (ex.getMessage() == null ? "请稍后重试" : ex.getMessage()));
            req.setAttribute("form", form);
            Web.forward(req, resp, "/WEB-INF/views/register.jsp");
        }
    }
}
