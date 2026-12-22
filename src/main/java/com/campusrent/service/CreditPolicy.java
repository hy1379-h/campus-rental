package com.campusrent.service;

import com.campusrent.db.Db;
import com.campusrent.model.User;
import com.campusrent.repo.UserRepo;
import com.campusrent.util.Dates;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class CreditPolicy {

    private CreditPolicy() {
    }

    public static final int INITIAL_CREDIT = 70;

    public static final class Tier {
        public final String code;
        public final String label;
        public final int totalLimitCents;
        public final int perOrderCapCents;
        public final int minCredit;
        public final int minDays;
        public final int minCompleted;
        public final int cleanDays;

        Tier(String code, String label, int totalLimitCents, int perOrderCapCents,
             int minCredit, int minDays, int minCompleted, int cleanDays) {
            this.code = code;
            this.label = label;
            this.totalLimitCents = totalLimitCents;
            this.perOrderCapCents = perOrderCapCents;
            this.minCredit = minCredit;
            this.minDays = minDays;
            this.minCompleted = minCompleted;
            this.cleanDays = cleanDays;
        }

        public String getCode() { return code; }
        public String getLabel() { return label; }
        public int getTotalLimitCents() { return totalLimitCents; }
        public int getPerOrderCapCents() { return perOrderCapCents; }
        public String getTotalLimitText() { return com.campusrent.util.Dicts.yuan(totalLimitCents); }
        public String getPerOrderCapText() { return com.campusrent.util.Dicts.yuan(perOrderCapCents); }
        public String getConditionText() {
            if (totalLimitCents == 0) {
                return "默认档位";
            }
            return "信用 ≥ " + minCredit + " · 注册 ≥ " + minDays + " 天 · 完成 ≥ " + minCompleted + " 单"
                    + (cleanDays > 0 ? " · 近 " + cleanDays + " 天无理赔违约" : "");
        }
    }

    public static final Tier L0 = new Tier("L0", "无授信", 0, 0, 0, 0, 0, 0);
    public static final Tier L1 = new Tier("L1", "基础授信", 20000, 20000, 80, 3, 1, 0);
    public static final Tier L2 = new Tier("L2", "标准授信", 40000, 30000, 90, 14, 3, 90);
    public static final Tier L3 = new Tier("L3", "优选授信", 60000, 40000, 95, 30, 6, 180);

    public static final Tier[] TIERS = {L0, L1, L2, L3};

    public static final class Assessment {
        public final Tier tier;
        public final int usedCents;
        public final String reason;
        public final String nextHint;

        Assessment(Tier tier, int usedCents, String reason, String nextHint) {
            this.tier = tier;
            this.usedCents = usedCents;
            this.reason = reason;
            this.nextHint = nextHint;
        }

        public int getRemainingCents() {
            return Math.max(0, tier.totalLimitCents - usedCents);
        }

        public Tier getTier() { return tier; }
        public int getUsedCents() { return usedCents; }
        public String getReason() { return reason; }
        public String getNextHint() { return nextHint; }

        public String getRemainingText() { return com.campusrent.util.Dicts.yuan(getRemainingCents()); }
        public String getUsedText() { return com.campusrent.util.Dicts.yuan(usedCents); }
        public boolean isBlocked() { return tier.totalLimitCents == 0; }
    }

    public static Assessment assess(long userId) {
        User user = UserRepo.findById(userId);
        if (user == null) {
            return new Assessment(L0, 0, "用户不存在", "");
        }
        int used = Db.count("SELECT COALESCE(credit_used_cents,0) FROM deposit_accounts WHERE user_id = ?",
                userId) > 0
                ? (int) Db.count("SELECT COALESCE(credit_used_cents,0) FROM deposit_accounts WHERE user_id = ?", userId)
                : 0;

        long openDisputes = Db.count("SELECT COUNT(*) FROM disputes WHERE renter_id = ? AND status = 'OPEN'", userId);
        long openClaims = Db.count("SELECT COUNT(*) FROM claims c JOIN orders o ON o.id = c.order_id "
                + "WHERE o.renter_id = ? AND c.status = 'OPEN'", userId);
        if (openDisputes + openClaims > 0) {
            return new Assessment(L0, used, "有未结的申诉 / 理赔，授信暂停", "处理完纠纷后自动恢复");
        }

        long openDebts = Db.count("SELECT COUNT(*) FROM debts WHERE user_id = ? AND status = 'OPEN'", userId);
        if (openDebts > 0) {
            return new Assessment(L0, used, "有未结清的追偿款", "补缴后恢复");
        }

        String cutoff = LocalDateTime.now().minusDays(180).format(Dates.DATETIME);
        long recent = Db.count("SELECT COUNT(*) FROM credit_events WHERE user_id = ? AND delta < 0 "
                + "AND reason LIKE '%理赔成立%' AND created_at >= ?", userId, cutoff);
        if (recent > 0) {
            return new Assessment(L0, used, "180 天内发生过理赔违约，授信冷却中", "冷却期结束后重新评估");
        }

        int score = user.getCreditScore();
        int days = daysSince(user.getCreatedAt());
        int completed = completedOrders(userId);

        Tier reached = L0;
        if (score >= L3.minCredit && days >= L3.minDays && completed >= L3.minCompleted) {
            reached = L3;
        } else if (score >= L2.minCredit && days >= L2.minDays && completed >= L2.minCompleted) {
            reached = L2;
        } else if (score >= L1.minCredit && days >= L1.minDays && completed >= L1.minCompleted) {
            reached = L1;
        }

        Tier next = nextTier(reached);
        String hint = next == null ? "已是最高档" : "升到 " + next.label + " 还需：" + gap(score, days, completed, next);
        String reason = reached == L0
                ? "条件未满足：" + gap(score, days, completed, L1)
                : "已满足 " + reached.label + " 条件";
        return new Assessment(reached, used, reason, hint);
    }

    private static Tier nextTier(Tier current) {
        for (int i = 0; i < TIERS.length - 1; i++) {
            if (TIERS[i] == current) {
                return TIERS[i + 1];
            }
        }
        return null;
    }

    private static String gap(int score, int days, int completed, Tier target) {
        StringBuilder sb = new StringBuilder();
        if (score < target.minCredit) {
            sb.append("信用还差 ").append(target.minCredit - score).append(" 分 ");
        }
        if (days < target.minDays) {
            sb.append("注册还差 ").append(target.minDays - days).append(" 天 ");
        }
        if (completed < target.minCompleted) {
            sb.append("再完成 ").append(target.minCompleted - completed).append(" 单");
        }
        return sb.length() == 0 ? "已满足" : sb.toString().trim();
    }

    private static int daysSince(String createdAt) {
        LocalDateTime created = Dates.parseDateTime(createdAt);
        if (created == null) {
            return 0;
        }
        return (int) Math.max(0, ChronoUnit.DAYS.between(created, LocalDateTime.now()));
    }

    private static int completedOrders(long userId) {
        return (int) Db.count("SELECT COUNT(*) FROM orders WHERE renter_id = ? AND status = 'COMPLETED'", userId);
    }

    public static int creditForOrder(Assessment a, int depositCents) {
        if (depositCents <= 0) {
            return 0;
        }
        int cap = Math.min(a.tier.perOrderCapCents, a.getRemainingCents());
        return Math.max(0, Math.min(depositCents, cap));
    }
}
