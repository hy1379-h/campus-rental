package com.campusrent.web;

import com.campusrent.model.Order;
import com.campusrent.model.OrderPhoto;
import com.campusrent.model.User;
import com.campusrent.repo.OrderRepo;
import com.campusrent.repo.PhotoRepo;
import com.campusrent.service.BookingService;
import com.campusrent.service.PhotoService;
import com.campusrent.util.Web;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

public class PhotoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        OrderPhoto photo = PhotoRepo.findById(id);
        if (photo == null) {
            resp.sendError(404);
            return;
        }
        Order order = OrderRepo.findById(photo.getOrderId());
        User me = Web.currentUser(req);
        if (order == null || me == null
                || (me.getId() != order.getRenterId() && me.getId() != order.getOwnerId() && !me.isAdmin())) {
            resp.sendError(403);
            return;
        }
        File file = PhotoService.resolveOrderPhoto(photo.getOrderId(), photo.getFileName(),
                "thumb".equals(Web.param(req, "s")) || "1".equals(Web.param(req, "s")));
        if (file == null) {
            resp.sendError(404);
            return;
        }
        String name = photo.getFileName().toLowerCase();

        resp.setHeader("Content-Type", name.endsWith(".png") ? "image/png"
                : name.endsWith(".webp") ? "image/webp" : "image/jpeg");
        resp.setHeader("Cache-Control", "private, max-age=3600");
        try (OutputStream out = resp.getOutputStream(); FileInputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long orderId = Web.longParam(req, "id", 0);
        String stage = Web.param(req, "stage");
        Order order = OrderRepo.findById(orderId);
        User me = Web.currentUser(req);
        if (order == null || me == null) {
            resp.sendError(404);
            return;
        }
        try {
            boolean isRenter = me.getId() == order.getRenterId();
            boolean isOwner = me.getId() == order.getOwnerId();
            if (!isRenter && !isOwner) {
                throw new BookingService.BizException("无权为该订单上传照片");
            }
            if ((OrderPhoto.STAGE_HANDOVER.equals(stage) || OrderPhoto.STAGE_RECEIVE.equals(stage)) && !isOwner) {
                throw new BookingService.BizException("出手 / 收回照片只能由物品主人上传");
            }
            if ((OrderPhoto.STAGE_PICKUP.equals(stage) || OrderPhoto.STAGE_RETURN.equals(stage)) && !isRenter) {
                throw new BookingService.BizException("到手 / 交还照片只能由租客上传");
            }
            Part part = req.getPart("file");
            PhotoService.saveOrderPhoto(orderId, stage, me.getId(), Web.param(req, "accessory"), part);
            com.campusrent.util.Audit.log(req, "ORDER_PHOTO", "ORDER", orderId,
                    "上传" + PhotoService.stageText(stage) + "照片");
            Web.flash(req.getSession(), "success", PhotoService.stageText(stage) + "已上传，已记入交接记录。");
        } catch (BookingService.BizException ex) {
            Web.flash(req.getSession(), "error", ex.getMessage());
        }
        Web.redirect(req, resp, "/order?id=" + orderId);
    }
}
