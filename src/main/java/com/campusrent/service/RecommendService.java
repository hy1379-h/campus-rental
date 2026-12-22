package com.campusrent.service;

import com.campusrent.db.Db;
import com.campusrent.model.Item;
import com.campusrent.repo.EventRepo;
import com.campusrent.repo.ItemRepo;
import com.campusrent.util.Dates;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 推荐服务：把“搜索词 + 浏览时长”折算成兴趣画像，再给物品打分。
 *
 * 权重规则（写在代码里，便于答辩讲清“为什么推荐这个”）：
 *   浏览一次            +1
 *   停留每 20 秒        +0.5，单次最多 +3
 *   搜索一次            +1.5（并记下关键词）
 *   租过一次            +5
 * 时间衰减：30 天内的记录按 1 - 天数/60 折减，最低 0.3。
 */
public final class RecommendService {

    private RecommendService() {
    }

    public static List<Map<String, Object>> forUser(long userId, int limit) {
        List<Map<String, Object>> events = EventRepo.recent(userId, 30, 300);

        Map<String, Double> categoryScore = new LinkedHashMap<String, Double>();
        Set<String> keywords = new LinkedHashSet<String>();
        Set<Long> viewed = new HashSet<Long>();
        Set<Long> rented = new HashSet<Long>();

        for (Map<String, Object> e : events) {
            String type = String.valueOf(e.get("type"));
            String category = (String) e.get("category");
            int dwell = e.get("dwellMs") == null ? 0 : ((Number) e.get("dwellMs")).intValue();
            double weight = 0;
            if ("VIEW".equals(type)) {
                weight = 1;
                Object itemId = e.get("itemId");
                if (itemId != null) {
                    viewed.add(((Number) itemId).longValue());
                }
            } else if ("DWELL".equals(type)) {
                weight = Math.min(3, dwell / 20000.0);
            } else if ("SEARCH".equals(type)) {
                weight = 1.5;
                String kw = (String) e.get("keyword");
                if (kw != null && !kw.trim().isEmpty()) {
                    keywords.add(kw.trim());
                }
            } else if ("RENT".equals(type)) {
                weight = 5;
                Object itemId = e.get("itemId");
                if (itemId != null) {
                    rented.add(((Number) itemId).longValue());
                }
            }
            if (weight <= 0) {
                continue;
            }
            double decay = decayOf((String) e.get("createdAt"));
            if (category != null && !category.isEmpty()) {
                Double old = categoryScore.get(category);
                categoryScore.put(category, (old == null ? 0 : old) + weight * decay);
            }
        }

        List<Item> candidates = new ArrayList<Item>();
        for (Item item : ItemRepo.listAll()) {
            if (!"ON_SHELF".equals(item.getStatus())) {
                continue;
            }
            if (item.getOwnerId() == userId) {
                continue;
            }
            if (rented.contains(item.getId())) {
                continue;
            }
            candidates.add(item);
        }

        final Map<String, Double> cat = categoryScore;
        List<Map<String, Object>> scored = new ArrayList<Map<String, Object>>();
        for (Item item : candidates) {
            double score = 0;
            String reason = "近期热门";

            Double catWeight = cat.get(item.getCategory());
            if (catWeight != null && catWeight > 0) {
                score += Math.min(6, catWeight) * 2.2;
                reason = "你最近常看「" + item.getCategory() + "」";
            }

            String hitKeyword = null;
            for (String kw : keywords) {
                String text = item.getTitle() + " " + (item.getDescription() == null ? "" : item.getDescription());
                if (text.contains(kw)) {
                    score += 3.2;
                    hitKeyword = kw;
                }
            }
            if (hitKeyword != null) {
                reason = "和「" + hitKeyword + "」相关";
            }

            score += Math.log1p(item.getRentCount()) * 1.6;
            score += item.getAvgRating() * 0.8;
            if (viewed.contains(item.getId())) {
                score += 1.4;
            }

            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("item", item);
            row.put("score", score);
            row.put("reason", reason);
            scored.add(row);
        }

        scored.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return Double.compare((Double) b.get("score"), (Double) a.get("score"));
            }
        });

        if (scored.size() > limit) {
            return new ArrayList<Map<String, Object>>(scored.subList(0, limit));
        }
        return scored;
    }

    public static String profileLabel(long userId) {
        List<Map<String, Object>> events = EventRepo.recent(userId, 30, 300);
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (Map<String, Object> e : events) {
            String category = (String) e.get("category");
            if (category == null || category.isEmpty()) {
                continue;
            }
            Integer old = counts.get(category);
            counts.put(category, old == null ? 1 : old + 1);
        }
        String best = null;
        int bestCount = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    private static double decayOf(String createdAt) {
        LocalDateTime time = Dates.parseDateTime(createdAt);
        if (time == null) {
            return 1;
        }
        long days = Math.max(0, ChronoUnit.DAYS.between(time, LocalDateTime.now()));
        return Math.max(0.3, 1 - days / 60.0);
    }
}