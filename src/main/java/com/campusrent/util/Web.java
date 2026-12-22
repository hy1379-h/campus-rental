package com.campusrent.util;

import com.campusrent.model.User;
import java.io.IOException;
import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public final class Web {

    private Web() {
    }

    public static String param(HttpServletRequest request, String name) {
        String v = request.getParameter(name);
        return v == null ? "" : v.trim();
    }

    public static int intParam(HttpServletRequest request, String name, int fallback) {
        try {
            return Integer.parseInt(param(request, name));
        } catch (Exception ex) {
            return fallback;
        }
    }

    public static long longParam(HttpServletRequest request, String name, long fallback) {
        try {
            return Long.parseLong(param(request, name));
        } catch (Exception ex) {
            return fallback;
        }
    }

    public static void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        RequestDispatcher dispatcher = request.getRequestDispatcher(view);
        dispatcher.forward(request, response);
    }

    public static void redirect(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        String ctx = request.getContextPath();
        String target = path.startsWith("/") ? path : "/" + path;
        response.sendRedirect(response.encodeRedirectURL(ctx + target));
    }

    public static void flash(HttpSession session, String type, String message) {
        if (session == null) {
            return;
        }
        if ("error".equals(type)) {
            session.setAttribute("flashError", message);
        } else if ("warn".equals(type)) {
            session.setAttribute("flashWarn", message);
        } else {
            session.setAttribute("flashSuccess", message);
        }
    }

    public static User currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object v = session.getAttribute("currentUser");
        return v instanceof User ? (User) v : null;
    }

    public static long uid(HttpServletRequest request) {
        User u = currentUser(request);
        return u == null ? 0L : u.getId();
    }

    public static boolean isAdmin(HttpServletRequest request) {
        User u = currentUser(request);
        return u != null && u.isAdmin();
    }

    public static String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
