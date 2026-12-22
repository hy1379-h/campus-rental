package com.campusrent.util;

import java.util.Arrays;
import java.util.List;

public final class Dicts {

    private Dicts() {
    }

    public static String yuan(int cents) {
        if (cents % 100 == 0) {
            return "¥" + String.format("%,d", cents / 100);
        }
        return "¥" + String.format("%,.2f", cents / 100.0);
    }

    public static int toCents(String yuanText) {
        if (yuanText == null || yuanText.trim().isEmpty()) {
            return -1;
        }
        try {
            double v = Double.parseDouble(yuanText.trim());
            if (v < 0 || v > 100000) {
                return -1;
            }
            return (int) Math.round(v * 100);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    public static final List<String> CATEGORIES = Arrays.asList(
            "摄影器材", "户外装备", "数码设备", "服饰正装", "工具五金", "乐器", "出行", "图书资料", "其他");

    public static String orderStatusText(String status) {
        if (status == null) {
            return "";
        }
        switch (status) {
            case "PENDING_PAY":    return "待支付押金";
            case "PENDING_OWNER":  return "待主人确认";
            case "PENDING_PICKUP": return "待取件";
            case "IN_USE":         return "租用中";
            case "PENDING_ACCEPT": return "待验收";
            case "COMPLETED":      return "已完成";
            case "CANCELLED":      return "已取消";
            case "OVERDUE":        return "已超期";
            case "CLAIMING":       return "理赔中";
            default:               return status;
        }
    }

    public static String orderStatusCss(String status) {
        if (status == null) {
            return "st-default";
        }
        switch (status) {
            case "PENDING_PAY":    return "st-warn";
            case "PENDING_OWNER":  return "st-warn";
            case "PENDING_PICKUP": return "st-info";
            case "IN_USE":         return "st-primary";
            case "PENDING_ACCEPT": return "st-info";
            case "COMPLETED":      return "st-ok";
            case "CANCELLED":      return "st-muted";
            case "OVERDUE":        return "st-danger";
            case "CLAIMING":       return "st-danger";
            default:               return "st-default";
        }
    }

    public static String itemStatusText(String status) {
        if ("ON_SHELF".equals(status)) {
            return "在架可租";
        }
        if ("OFF_SHELF".equals(status)) {
            return "已下架";
        }
        if ("AUDITING".equals(status)) {
            return "审核中";
        }
        return status == null ? "" : status;
    }

    public static String itemStatusCss(String status) {
        if ("ON_SHELF".equals(status)) {
            return "st-ok";
        }
        if ("AUDITING".equals(status)) {
            return "st-warn";
        }
        return "st-muted";
    }

    public static String depositTypeText(String type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case "DEPOSIT":  return "充值";
            case "WITHDRAW": return "提现";
            case "HOLD":     return "冻结保证金";
            case "UNFREEZE": return "解冻保证金";
            case "DEDUCT":   return "扣除赔付";
            case "COMPENSATE": return "赔付入账";
            default:         return type;
        }
    }

    public static String depositTypeCss(String type) {
        if (type == null) {
            return "st-default";
        }
        switch (type) {
            case "DEPOSIT":  return "st-ok";
            case "UNFREEZE": return "st-ok";
            case "COMPENSATE": return "st-ok";
            case "WITHDRAW": return "st-muted";
            case "HOLD":     return "st-warn";
            case "DEDUCT":   return "st-danger";
            default:         return "st-default";
        }
    }

    public static String creditLevel(int score) {
        if (score >= 95) {
            return "优秀";
        }
        if (score >= 80) {
            return "良好";
        }
        if (score >= 60) {
            return "一般";
        }
        return "受限";
    }

    public static String creditLevelCss(int score) {
        if (score >= 95) {
            return "st-ok";
        }
        if (score >= 60) {
            return "st-warn";
        }
        return "st-danger";
    }

    public static String photoStageText(String stage) {
        if (stage == null) {
            return "";
        }
        switch (stage) {
            case "HANDOVER": return "出手照片";
            case "PICKUP":   return "到手照片";
            case "RETURN":   return "交还照片";
            case "RECEIVE":  return "收回照片";
            default:         return stage;
        }
    }

    public static String payMethodText(String method) {
        if (method == null || method.isEmpty()) {
            return "未填写";
        }
        switch (method) {
            case "WECHAT": return "微信转账";
            case "ALIPAY": return "支付宝";
            case "CASH":   return "当面交付";
            default:       return method;
        }
    }

    public static String claimTypeText(String type) {
        if ("LOST".equals(type)) {
            return "物品丢失";
        }
        if ("DAMAGE".equals(type)) {
            return "物品损坏";
        }
        return type == null ? "" : type;
    }

    public static String disputeStatusText(String status) {
        if ("OPEN".equals(status)) {
            return "待仲裁";
        }
        if ("UPHELD".equals(status)) {
            return "申诉成立";
        }
        if ("REJECTED".equals(status)) {
            return "申诉驳回";
        }
        return status == null ? "" : status;
    }

    public static String disputeStatusCss(String status) {
        if ("OPEN".equals(status)) {
            return "st-warn";
        }
        if ("UPHELD".equals(status)) {
            return "st-ok";
        }
        return "st-muted";
    }

    public static String debtStatusText(String status) {
        if ("OPEN".equals(status)) {
            return "待补缴";
        }
        if ("PAID".equals(status)) {
            return "已补缴";
        }
        return status == null ? "" : status;
    }

    public static String debtStatusCss(String status) {
        return "OPEN".equals(status) ? "st-danger" : "st-ok";
    }

    public static String claimStatusText(String status) {
        if ("OPEN".equals(status)) {
            return "待处理";
        }
        if ("APPROVED".equals(status)) {
            return "已赔付";
        }
        if ("REJECTED".equals(status)) {
            return "已驳回";
        }
        return status == null ? "" : status;
    }

    public static String claimStatusCss(String status) {
        if ("OPEN".equals(status)) {
            return "st-warn";
        }
        if ("APPROVED".equals(status)) {
            return "st-danger";
        }
        return "st-muted";
    }
}
