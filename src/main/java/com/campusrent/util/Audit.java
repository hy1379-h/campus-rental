package com.campusrent.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.http.HttpServletRequest;

/**
 * 写入用户操作审计日志（登录、退出、资料修改、物品增删改、订单与后台操作等）。
 * 日志写入失败不影响主业务，仅记录到应用日志。
 */
public final class Audit {

    private static final Logger LOGGER = Logger.getLogger(Audit.class.getName());
    private static final Map<String, String> LABELS;

    static {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("LOGIN", "登录");
        m.put("LOGIN_FAIL", "登录失败");
        m.put("LOGOUT", "退出登录");
        m.put("REGISTER", "注册账号");
        m.put("PROFILE_UPDATE", "修改个人资料");
        m.put("PASSWORD_CHANGE", "修改密码");
        m.put("ITEM_CREATE", "发布物品");
        m.put("ITEM_UPDATE", "编辑物品");
        m.put("ITEM_DELETE", "删除物品");
        m.put("ITEM_TOGGLE", "上架/下架");
        m.put("ITEM_BLOCK", "锁定不可租日期");
        m.put("ITEM_UNBLOCK", "解除日期锁定");
        m.put("ITEM_PHOTO", "补传实拍照片");
        m.put("ITEM_3D", "发起 3D 重建");
        m.put("ORDER_CREATE", "创建租借订单");
        m.put("ORDER_CONFIRM", "确认出租");
        m.put("ORDER_REJECT", "拒绝租借申请");
        m.put("ORDER_CANCEL", "取消订单");
        m.put("ORDER_PICKUP", "取件交接");
        m.put("ORDER_RETURN", "发起归还");
        m.put("ORDER_ACCEPT", "验收完成");
        m.put("ORDER_CLAIM", "发起理赔");
        m.put("ORDER_DISPUTE", "发起申诉");
        m.put("ORDER_DEBT", "补缴欠款");
        m.put("ORDER_REVIEW", "提交评价");
        m.put("ORDER_PHOTO", "上传交接照片");
        m.put("WALLET_TOPUP", "保证金充值");
        m.put("WALLET_WITHDRAW", "保证金提现");
        m.put("WALLET_EXPORT", "导出钱包流水");
        m.put("ADMIN_CLAIM_RESOLVE", "后台理赔仲裁");
        m.put("ADMIN_DISPUTE_RESOLVE", "后台申诉仲裁");
        m.put("ADMIN_EXPORT", "后台导出数据");
        m.put("LOG_EXPORT", "导出操作日志");
        LABELS = Collections.unmodifiableMap(m);
    }

    private Audit() {
    }

    public static Map<String, String> labels() {
        return LABELS;
    }

    public static String label(String action) {
        String v = LABELS.get(action);
        return v == null ? (action == null ? "" : action) : v;
    }

    public static void log(HttpServletRequest req, String action, String targetType, Long targetId, String detail) {
        log(Web.currentUser(req), req, action, targetType, targetId, detail);
    }

    public static void log(com.campusrent.model.User actor, HttpServletRequest req,
                           String action, String targetType, Long targetId, String detail) {
        try {
            if (actor == null && req != null) {
                actor = Web.currentUser(req);
            }
            String ip = "";
            if (req != null) {
                String forwarded = req.getHeader("X-Forwarded-For");
                if (forwarded != null && !forwarded.trim().isEmpty()) {
                    ip = forwarded.split(",")[0].trim();
                } else {
                    ip = req.getRemoteAddr();
                }
            }
            String text = detail == null ? "" : detail;
            if (text.length() > 500) {
                text = text.substring(0, 500);
            }
            com.campusrent.repo.AuditRepo.insert(
                    actor == null ? null : Long.valueOf(actor.getId()),
                    actor == null ? "" : actor.getUsername(),
                    actor == null ? "" : actor.getRealName(),
                    action, targetType == null ? "" : targetType, targetId, text,
                    ip == null ? "" : ip);
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "写入操作日志失败: " + action, ex);
        }
    }
}
