package com.campusrent.web;

import com.campusrent.model.User;
import com.campusrent.util.Audit;
import com.campusrent.util.Web;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            User user = Web.currentUser(req);
            if (user != null) {
                Audit.log(user, req, "LOGOUT", "USER", user.getId(), "退出登录");
            }
            session.invalidate();
        }
        Web.redirect(req, resp, "/login");
    }
}
