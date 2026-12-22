package com.campusrent.web;

import com.campusrent.model.Item;
import com.campusrent.model.User;
import com.campusrent.repo.EventRepo;
import com.campusrent.repo.ItemRepo;
import com.campusrent.util.Web;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class TrackServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User me = Web.currentUser(req);
        if (me == null) {
            resp.setStatus(204);
            return;
        }
        long itemId = Web.longParam(req, "itemId", 0);
        int seconds = (int) Web.longParam(req, "dwell", 0);
        if (itemId <= 0 || seconds <= 0) {
            resp.setStatus(204);
            return;
        }
        Item item = ItemRepo.findById(itemId);
        if (item == null) {
            resp.setStatus(204);
            return;
        }
        EventRepo.track(me.getId(), "DWELL", itemId, item.getCategory(), null,
                Math.min(seconds, 1800) * 1000);
        resp.setStatus(204);
    }
}