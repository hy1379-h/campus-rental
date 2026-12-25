package com.campusrent.web;

import com.campusrent.model.User;
import com.campusrent.repo.UserRepo;
import com.campusrent.util.Audit;
import com.campusrent.util.Web;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (Web.currentUser(req) != null) {
            Web.redirect(req, resp, "/items");
            return;
        }
        Web.forward(req, resp, "/WEB-INF/views/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String username = Web.param(req, "username");
        String password = Web.param(req, "password");
        User user = UserRepo.authenticate(username, password);
        if (user == null) {
            Audit.log((User) null, req, "LOGIN_FAIL", "USER", null, "登录失败，账号：" + username);
            req.setAttribute("error", "账号或口令不正确，请重试");
            req.setAttribute("username", username);
            Web.forward(req, resp, "/WEB-INF/views/login.jsp");
            return;
        }
        HttpSession session = req.getSession(true);
        session.setAttribute("currentUser", user);
        session.setMaxInactiveInterval(60 * 60 * 4);
        Audit.log(user, req, "LOGIN", "USER", user.getId(), "登录成功");
        Web.redirect(req, resp, "/items");
    }
}
