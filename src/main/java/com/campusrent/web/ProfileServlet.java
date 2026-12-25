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

/** 个人资料编辑与修改密码。 */
public class ProfileServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User me = Web.currentUser(req);
        if (me == null) {
            Web.redirect(req, resp, "/login");
            return;
        }
        User fresh = UserRepo.findById(me.getId());
        if (fresh != null) {
            req.getSession().setAttribute("currentUser", fresh);
            req.setAttribute("profile", fresh);
        }
        Web.forward(req, resp, "/WEB-INF/views/profile.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User me = Web.currentUser(req);
        if (me == null) {
            Web.redirect(req, resp, "/login");
            return;
        }
        String path = req.getServletPath();
        if ("/profile/password".equals(path)) {
            changePassword(req, resp, me);
        } else {
            updateProfile(req, resp, me);
        }
    }

    private void updateProfile(HttpServletRequest req, HttpServletResponse resp, User me) throws IOException {
        String realName = Web.param(req, "realName");
        String studentNo = Web.param(req, "studentNo");
        String error = null;
        if (realName.length() < 2 || realName.length() > 20) {
            error = "请填写真实姓名（2–20 个字）";
        } else if (!studentNo.matches("^\\d{13}$")) {
            error = "学号需为 13 位数字（例如 2023110100001）";
        } else if (UserRepo.studentNoExists(studentNo, me.getId())) {
            error = "该学号已被其他账号使用";
        }
        if (error != null) {
            Web.flash(req.getSession(), "error", error);
            Web.redirect(req, resp, "/profile");
            return;
        }
        User fresh = UserRepo.findById(me.getId());
        UserRepo.updateProfile(me.getId(), realName, studentNo);
        User updated = UserRepo.findById(me.getId());
        if (updated != null) {
            req.getSession().setAttribute("currentUser", updated);
        }
        Audit.log(updated == null ? me : updated, req, "PROFILE_UPDATE", "USER", me.getId(),
                "姓名：" + (fresh == null ? "" : fresh.getRealName()) + " → " + realName
                        + "；学号：" + (fresh == null ? "" : fresh.getStudentNo()) + " → " + studentNo);
        Web.flash(req.getSession(), "success", "个人资料已保存");
        Web.redirect(req, resp, "/profile");
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp, User me) throws IOException {
        String current = req.getParameter("currentPassword") == null ? "" : req.getParameter("currentPassword");
        String next = req.getParameter("newPassword") == null ? "" : req.getParameter("newPassword");
        String confirm = req.getParameter("confirmPassword") == null ? "" : req.getParameter("confirmPassword");
        String error = null;
        if (UserRepo.authenticate(me.getUsername(), current) == null) {
            error = "当前密码不正确";
        } else if (next.length() < 6 || next.length() > 32) {
            error = "新密码长度需为 6–32 位";
        } else if (!next.equals(confirm)) {
            error = "两次输入的新密码不一致";
        } else if (next.equals(current)) {
            error = "新密码不能与当前密码相同";
        }
        if (error != null) {
            Web.flash(req.getSession(), "error", error);
            Web.redirect(req, resp, "/profile");
            return;
        }
        UserRepo.updatePassword(me.getId(), next);
        Audit.log(me, req, "PASSWORD_CHANGE", "USER", me.getId(), "修改登录密码");
        Web.flash(req.getSession(), "success", "登录密码已更新，下次登录请使用新密码");
        Web.redirect(req, resp, "/profile");
    }
}
