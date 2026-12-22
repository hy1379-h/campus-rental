package com.campusrent.service;

import com.campusrent.model.Item;
import com.campusrent.repo.ItemRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.util.Dates;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 回本账本：把一件物品当成一笔投资来算。
 *
 *   已回本金额  = 已完成订单的租金合计
 *   回本进度    = 已回本 / 买入价
 *   出租率      = 已出租天数 / 上架天数
 *   月均净收入  = 已回本 / 上架月数 - 年维护成本 / 12
 *   预计回本    = 剩余金额 / 月均净收入（月）
 */
public final class ReturnService {

    private ReturnService() {
    }

    public static Map<String, Object> stats(Item item) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        int purchase = item.getPurchaseCents();
        Map<String, Object> income = OrderRepo.incomeStats(item.getId());
        int earned = income == null ? 0 : ((Number) income.get("income")).intValue();
        int rentedDays = income == null ? 0 : ((Number) income.get("days")).intValue();
        int orderCount = income == null ? 0 : ((Number) income.get("count")).intValue();

        String created = ItemRepo.createdAt(item.getId());
        LocalDateTime createdTime = Dates.parseDateTime(created);
        long listedDays = createdTime == null ? 1
                : Math.max(1, ChronoUnit.DAYS.between(createdTime, LocalDateTime.now()));
        double months = Math.max(0.5, listedDays / 30.0);
        double occupancy = Math.min(1.0, rentedDays / (double) listedDays);

        int monthlyGross = (int) Math.round(earned / months);
        int monthlyNet = Math.max(0, monthlyGross - item.getMaintainCents() / 12);
        int remaining = Math.max(0, purchase - earned);
        int percent = purchase <= 0 ? 0 : (int) Math.min(100, Math.round(earned * 100.0 / purchase));

        Integer monthsLeft = null;
        String etaText = "—";
        boolean etaReliable = false;
        if (purchase > 0 && remaining == 0) {
            monthsLeft = 0;
            etaText = "已回本";
            etaReliable = true;
        } else if (monthlyNet > 0) {
            monthsLeft = (int) Math.ceil(remaining / (double) monthlyNet);
            etaReliable = monthsLeft <= 60;
            if (etaReliable) {
                etaText = LocalDate.now().plusMonths(monthsLeft).toString();
            }
        }

        result.put("hasPrice", purchase > 0);
        result.put("inferred", item.isPurchaseInferred());
        result.put("basisLabel", item.isPurchaseInferred() ? "估值" : "买入价");
        result.put("purchase", purchase);
        result.put("purchaseText", item.getPurchaseText());
        result.put("earned", earned);
        result.put("earnedText", com.campusrent.util.Dicts.yuan(earned));
        result.put("percent", percent);
        result.put("remainingText", com.campusrent.util.Dicts.yuan(remaining));
        result.put("rentedDays", rentedDays);
        result.put("listedDays", (int) listedDays);
        result.put("occupancyPercent", (int) Math.round(occupancy * 100));
        result.put("orderCount", orderCount);
        result.put("monthlyIncomeText", com.campusrent.util.Dicts.yuan(monthlyGross));
        result.put("monthlyNetText", com.campusrent.util.Dicts.yuan(monthlyNet));
        result.put("monthsLeft", monthsLeft);
        result.put("etaReliable", etaReliable);
        result.put("etaText", etaText);
        result.put("payback", purchase > 0 && remaining == 0);
        result.put("maintainText", com.campusrent.util.Dicts.yuan(item.getMaintainCents()));
        return result;
    }
}