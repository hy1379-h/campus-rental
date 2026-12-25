package com.campusrent.web;

import com.campusrent.model.Item;
import com.campusrent.model.ItemPhoto;
import com.campusrent.model.User;
import com.campusrent.repo.ItemPhotoRepo;
import com.campusrent.repo.ItemRepo;
import com.campusrent.repo.OrderRepo;
import com.campusrent.service.BookingService;
import com.campusrent.service.Model3dService;
import com.campusrent.service.PhotoService;
import com.campusrent.util.Audit;
import com.campusrent.util.Dates;
import com.campusrent.util.Dicts;
import com.campusrent.util.Web;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

public class ItemServlet extends HttpServlet {
    /** 发布页按角度槽位上传：字段名 -> sort_no（0=正面 … 7=细节 2）。 */
    private static final String[] PHOTO_FIELDS = {
            "photo_front", "photo_back", "photo_left", "photo_right",
            "photo_top", "photo_bottom", "photo_detail1", "photo_detail2"
    };
    private static final String[] ANGLE_LABELS = {
            "① 正面", "② 背面", "③ 左侧", "④ 右侧",
            "⑤ 顶部", "⑥ 底面", "⑦ 细节特写 1", "⑧ 细节特写 2"
    };

    private static int photoSlot(String fieldName) {
        if (fieldName == null) {
            return -1;
        }
        for (int i = 0; i < PHOTO_FIELDS.length; i++) {
            if (PHOTO_FIELDS[i].equals(fieldName)) {
                return i;
            }
        }
        return -1;
    }


    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/items".equals(path)) {
            list(req, resp);
        } else if ("/item".equals(path)) {
            detail(req, resp);
        } else if ("/publish".equals(path)) {
            publishForm(req, resp);
        } else if ("/my-items".equals(path)) {
            mine(req, resp);
        } else if ("/item/photo".equals(path)) {
            viewPhoto(req, resp);
        } else if ("/item/model3d".equals(path)) {
            viewModel(req, resp);
        } else if ("/item/model3d/status".equals(path)) {
            modelStatus(req, resp);
        } else {
            resp.sendError(404);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/publish".equals(path)) {
            publish(req, resp);
        } else if ("/item/toggle".equals(path)) {
            toggle(req, resp);
        } else if ("/item/block".equals(path)) {
            block(req, resp);
        } else if ("/item/unblock".equals(path)) {
            unblock(req, resp);
        } else if ("/item/photo".equals(path)) {
            uploadPhoto(req, resp);
        } else if ("/item/model3d/generate".equals(path)) {
            generateModel(req, resp);
        } else if ("/item/delete".equals(path)) {
            delete(req, resp);
        } else {
            resp.sendError(404);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String category = Web.param(req, "category");
        String keyword = Web.param(req, "keyword");
        LocalDate from = Dates.parse(Web.param(req, "from"));
        LocalDate to = Dates.parse(Web.param(req, "to"));
        if (from != null && to == null) {
            to = from;
        }
        if (to != null && from == null) {
            from = to;
        }
        if (from != null && to != null && to.isBefore(from)) {
            LocalDate t = from;
            from = to;
            to = t;
        }
        String sort = Web.param(req, "sort");
        if (!"newest".equals(sort) && !"hot".equals(sort) && !"price_asc".equals(sort)
                && !"price_desc".equals(sort) && !"deposit_asc".equals(sort) && !"rating".equals(sort)) {
            sort = "hot";
        }
        final int pageSize = 9;
        long total = ItemRepo.countSearch(category, keyword, from, to);
        int pages = (int) Math.max(1L, (total + pageSize - 1) / pageSize);
        int pageNo = Web.intParam(req, "page", 1);
        if (pageNo < 1) {
            pageNo = 1;
        }
        if (pageNo > pages) {
            pageNo = pages;
        }
        List<Item> items = ItemRepo.search(category, keyword, from, to, sort, pageSize, (pageNo - 1) * pageSize);
        req.setAttribute("items", items);

        User viewer = Web.currentUser(req);
        if (viewer != null) {
            if (!keyword.isEmpty()) {
                com.campusrent.repo.EventRepo.track(viewer.getId(), "SEARCH", null, null, keyword, 0);
            }
            req.setAttribute("recommendations",
                    com.campusrent.service.RecommendService.forUser(viewer.getId(), 4));
            req.setAttribute("profileCategory",
                    com.campusrent.service.RecommendService.profileLabel(viewer.getId()));
        }

        java.util.List<java.util.Map<String, Object>> board = new java.util.ArrayList<java.util.Map<String, Object>>();
        for (Item it : ItemRepo.listAll()) {
            if (!it.isHasPurchasePrice() || !"ON_SHELF".equals(it.getStatus())) {
                continue;
            }
            java.util.Map<String, Object> stats = com.campusrent.service.ReturnService.stats(it);
            if (((Number) stats.get("percent")).intValue() <= 0) {
                continue;
            }
            java.util.Map<String, Object> row = new java.util.LinkedHashMap<String, Object>();
            row.put("item", it);
            row.put("stats", stats);
            board.add(row);
        }
        board.sort((a, b) -> ((Number) ((java.util.Map<String, Object>) b.get("stats")).get("percent")).intValue()
                - ((Number) ((java.util.Map<String, Object>) a.get("stats")).get("percent")).intValue());
        req.setAttribute("paybackBoard", board.size() > 3 ? board.subList(0, 3) : board);
        req.setAttribute("categories", Dicts.CATEGORIES);
        req.setAttribute("category", category);
        req.setAttribute("keyword", keyword);
        req.setAttribute("from", from == null ? "" : Dates.format(from));
        req.setAttribute("to", to == null ? "" : Dates.format(to));
        req.setAttribute("sort", sort);
        req.setAttribute("pageNo", pageNo);
        req.setAttribute("pages", pages);
        req.setAttribute("totalOnShelf", total);
        req.setAttribute("query", listQuery(category, keyword,
                from == null ? "" : Dates.format(from), to == null ? "" : Dates.format(to), sort));
        Web.forward(req, resp, "/WEB-INF/views/items.jsp");
    }

    private String listQuery(String category, String keyword, String from, String to, String sort) {
        StringBuilder sb = new StringBuilder();
        appendQuery(sb, "category", category);
        appendQuery(sb, "keyword", keyword);
        appendQuery(sb, "from", from);
        appendQuery(sb, "to", to);
        appendQuery(sb, "sort", sort);
        return sb.toString();
    }

    private void appendQuery(StringBuilder sb, String key, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        try {
            sb.append(key).append('=').append(URLEncoder.encode(value, "UTF-8")).append('&');
        } catch (Exception ignore) {
        }
    }

    private void detail(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id = Web.longParam(req, "id", 0);
        Item item = ItemRepo.findById(id);
        if (item == null) {
            resp.sendError(404);
            return;
        }
        if ("DELETED".equals(item.getStatus())) {
            resp.sendError(404);
            return;
        }
        if (Model3dService.resetIfStale(item)) {
            item = ItemRepo.findById(id);
            if (item == null) {
                resp.sendError(404);
                return;
            }
        }
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(29);
        List<Map<String, Object>> blocks = ItemRepo.blocks(id, today, end);

        List<Map<String, Object>> days = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < 30; i++) {
            LocalDate d = today.plusDays(i);
            String ds = Dates.format(d);
            String state = "free";
            for (Map<String, Object> b : blocks) {
                String bs = String.valueOf(b.get("start"));
                String be = String.valueOf(b.get("end"));
                if (ds.compareTo(bs) >= 0 && ds.compareTo(be) <= 0) {
                    state = "RENTED".equals(String.valueOf(b.get("kind"))) ? "booked" : "blocked";
                    break;
                }
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("day", d.getDayOfMonth());
            m.put("date", ds);
            m.put("state", state);
            m.put("today", i == 0);
            days.add(m);
        }

        User me = Web.currentUser(req);
        if (me != null && me.getId() != item.getOwnerId()) {
            com.campusrent.repo.EventRepo.track(me.getId(), "VIEW", item.getId(), item.getCategory(), null, 0);
        }
        req.setAttribute("item", item);
        req.setAttribute("accessories", ItemRepo.accessories(id));
        req.setAttribute("itemPhotos", com.campusrent.repo.ItemPhotoRepo.byItem(id));
        req.setAttribute("reviews", OrderRepo.reviewsOfItem(id));
        req.setAttribute("days", days);
        req.setAttribute("offset", today.getDayOfWeek().getValue() - 1);
        req.setAttribute("today", Dates.format(today));
        req.setAttribute("maxDate", Dates.format(today.plusDays(item.getAdvanceDays())));
        req.setAttribute("isOwner", me != null && me.getId() == item.getOwnerId());
        int creditUse = 0;
        if (me != null) {
            creditUse = com.campusrent.service.CreditPolicy.creditForOrder(
                    com.campusrent.service.CreditPolicy.assess(me.getId()), item.getDepositCents());
        }
        req.setAttribute("creditUse", creditUse);
        req.setAttribute("creditUseText", com.campusrent.util.Dicts.yuan(creditUse));
        req.setAttribute("payableDeposit", item.getDepositCents() - creditUse);
        int beDays = item.getPricePerDayCents() > 0
                ? (int) Math.ceil(item.getPurchaseCents() / (double) item.getPricePerDayCents()) : 0;
        req.setAttribute("breakEvenDays", beDays);
        int spent = me != null ? com.campusrent.repo.OrderRepo.spentOnItem(me.getId(), item.getId()) : 0;
        req.setAttribute("spentCents", spent);
        req.setAttribute("spentText", com.campusrent.util.Dicts.yuan(spent));
        req.setAttribute("spentPercent", item.getPurchaseCents() > 0
                ? (int) Math.round(spent * 100.0 / item.getPurchaseCents()) : 0);
        req.setAttribute("payableText", com.campusrent.util.Dicts.yuan(item.getDepositCents() - creditUse));
        Web.forward(req, resp, "/WEB-INF/views/item.jsp");
    }

    private void mine(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long uid = Web.uid(req);
        List<Item> items = ItemRepo.listByOwner(uid);
        Map<Long, List<Map<String, Object>>> blocks = new LinkedHashMap<Long, List<Map<String, Object>>>();
        for (Item item : items) {
            blocks.put(item.getId(), ItemRepo.manualBlocks(item.getId()));
        }
        Map<Long, Map<String, Object>> returns = new LinkedHashMap<Long, Map<String, Object>>();
        Map<Long, Integer> activeOrders = new LinkedHashMap<Long, Integer>();
        for (Item item : items) {
            returns.put(item.getId(), com.campusrent.service.ReturnService.stats(item));
            activeOrders.put(item.getId(), (int) com.campusrent.db.Db.count(
                    "SELECT COUNT(*) FROM orders WHERE item_id = ? AND status NOT IN ('COMPLETED', 'CANCELLED')",
                    item.getId()));
        }
        req.setAttribute("items", items);
        req.setAttribute("blocks", blocks);
        req.setAttribute("returns", returns);
        req.setAttribute("activeOrders", activeOrders);
        req.setAttribute("categories", Dicts.CATEGORIES);
        Web.forward(req, resp, "/WEB-INF/views/my-items.jsp");
    }

    private boolean isEditable(Item item) {
        return item != null && !"DELETED".equals(item.getStatus())
                && ("ON_SHELF".equals(item.getStatus()) || "OFF_SHELF".equals(item.getStatus()));
    }

    private Item loadEditableItem(HttpServletRequest req, HttpServletResponse resp, long editId) throws IOException {
        Item item = ItemRepo.findById(editId);
        if (item == null || item.getOwnerId() != Web.uid(req) || !isEditable(item)) {
            String msg = "无权编辑该物品，或当前状态不可编辑（有进行中/审核中订单时请先完成订单）。";
            Web.flash(req.getSession(), "error", msg);
            Web.redirect(req, resp, "/my-items");
            return null;
        }
        return item;
    }

    private String plain(int cents) {
        return String.format(Locale.ROOT, "%.2f", cents / 100.0);
    }

    private Map<String, ItemPhoto> existingPhotos(long itemId) {
        Map<String, ItemPhoto> map = new LinkedHashMap<String, ItemPhoto>();
        for (ItemPhoto ph : ItemPhotoRepo.byItem(itemId)) {
            String key = String.valueOf(ph.getSortNo());
            if (ph.getSortNo() >= 0 && ph.getSortNo() < 8 && !map.containsKey(key)) {
                map.put(key, ph);
            }
        }
        return map;
    }

    private Map<String, String> formOf(Item item) {
        Map<String, String> f = new LinkedHashMap<String, String>();
        f.put("title", item.getTitle());
        f.put("category", item.getCategory());
        f.put("price", plain(item.getPricePerDayCents()));
        f.put("deposit", plain(item.getDepositCents()));
        f.put("value", plain(item.getValueCents()));
        f.put("purchase", item.getRawPurchaseCents() > 0 ? plain(item.getRawPurchaseCents()) : "");
        f.put("purchasedAt", item.getPurchasedAt());
        f.put("maintain", plain(item.getMaintainCents()));
        f.put("advanceDays", String.valueOf(item.getAdvanceDays()));
        f.put("minDays", String.valueOf(item.getMinDays()));
        f.put("maxDays", String.valueOf(item.getMaxDays()));
        f.put("description", item.getDescription());
        f.put("flaws", item.getFlawsNote());
        StringBuilder acc = new StringBuilder();
        for (Map<String, Object> a : ItemRepo.accessories(item.getId())) {
            if (acc.length() > 0) {
                acc.append('\n');
            }
            acc.append(a.get("name"));
            int penalty = ((Number) a.get("penaltyCents")).intValue();
            if (penalty > 0) {
                acc.append('|').append(plain(penalty));
            }
        }
        f.put("accessories", acc.toString());
        return f;
    }

    private Map<String, String> formOf(HttpServletRequest req) {
        Map<String, String> f = new LinkedHashMap<String, String>();
        for (String key : new String[]{"title", "category", "price", "deposit", "value", "purchase",
                "purchasedAt", "maintain", "advanceDays", "minDays", "maxDays",
                "description", "flaws", "accessories"}) {
            f.put(key, Web.param(req, key));
        }
        return f;
    }

    private void forwardPublishError(HttpServletRequest req, HttpServletResponse resp,
                                     String error, long editId, boolean want3d) throws ServletException, IOException {
        req.setAttribute("categories", Dicts.CATEGORIES);
        req.setAttribute("error", error);
        req.setAttribute("editing", editId > 0);
        req.setAttribute("want3d", want3d);
        req.setAttribute("f", formOf(req));
        if (editId > 0) {
            req.setAttribute("editItem", ItemRepo.findById(editId));
            req.setAttribute("existingPhotos", existingPhotos(editId));
        }
        Web.forward(req, resp, "/WEB-INF/views/publish.jsp");
    }

    private void publishForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("categories", Dicts.CATEGORIES);
        long editId = Web.longParam(req, "id", 0);
        if (editId > 0) {
            Item item = loadEditableItem(req, resp, editId);
            if (item == null) {
                return;
            }
            req.setAttribute("editing", true);
            req.setAttribute("editItem", item);
            req.setAttribute("f", formOf(item));
            req.setAttribute("existingPhotos", existingPhotos(item.getId()));
            req.setAttribute("want3d", false);
        } else {
            Map<String, String> f = new LinkedHashMap<String, String>();
            f.put("advanceDays", "30");
            f.put("minDays", "1");
            f.put("maxDays", "30");
            req.setAttribute("f", f);
            req.setAttribute("editing", false);
            req.setAttribute("want3d", true);
        }
        Web.forward(req, resp, "/WEB-INF/views/publish.jsp");
    }

    private void publish(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long uid = Web.uid(req);
        long editId = Web.longParam(req, "id", 0);
        Item existing = null;
        if (editId > 0) {
            existing = loadEditableItem(req, resp, editId);
            if (existing == null) {
                return;
            }
        }
        String title = Web.param(req, "title");
        String category = Web.param(req, "category");
        String description = Web.param(req, "description");
        String emoji = Web.param(req, "emoji");
        String flaws = Web.param(req, "flaws");
        String color = Web.param(req, "color");
        int deposit = Dicts.toCents(Web.param(req, "deposit"));
        int price = Dicts.toCents(Web.param(req, "price"));
        int value = Dicts.toCents(Web.param(req, "value"));
        if (value < 0) {
            value = 0;
        }
        int minDays = Web.intParam(req, "minDays", 1);
        int maxDays = Web.intParam(req, "maxDays", 30);
        int advanceDays = Web.intParam(req, "advanceDays", 30);
        int purchase = Dicts.toCents(Web.param(req, "purchase"));
        if (purchase < 0) {
            purchase = 0;
        }
        String purchasedAt = Web.param(req, "purchasedAt");
        int maintain = Dicts.toCents(Web.param(req, "maintain"));
        if (maintain < 0) {
            maintain = 0;
        }
        boolean want3d = "1".equals(Web.param(req, "generate3d")) || "on".equalsIgnoreCase(Web.param(req, "generate3d"));

        String error = null;

        int maxDeposit = Math.min(value * 60 / 100, price * 30);
        if (title.isEmpty() || title.length() > 60) {
            error = "请填写物品名称（60 字以内）";
        } else if (category.isEmpty()) {
            error = "请选择品类";
        } else if (price <= 0) {
            error = "日租金必须大于 0";
        } else if (value <= 0) {
            error = "请填写物品估值，丢失时按「估值 × 折旧系数」赔付";
        } else if (deposit < 0) {
            error = "保证金格式不正确";
        } else if (deposit > maxDeposit) {
            error = "保证金不能超过 " + Dicts.yuan(maxDeposit)
                    + "（取「估值 60%」与「日租 30 倍」的较小值）";
        } else if (minDays < 1 || maxDays < minDays || maxDays > 365) {
            error = "租期范围不合理（最少 1 天，最长不超过 365 天）";
        }
        if (error != null) {
            forwardPublishError(req, resp, error, editId, want3d);
            return;
        }
        if (emoji.isEmpty()) {
            emoji = existing != null ? existing.getCoverEmoji() : "📦";
        }
        if (color.isEmpty()) {
            color = existing != null ? existing.getCoverColor() : "#5b5bd6";
        }
        if (description.length() > 500) {
            description = description.substring(0, 500);
        }

        String flawsNote = flaws.length() > 300 ? flaws.substring(0, 300) : flaws;
        Item item;
        long itemId;
        int replacedPhotos = 0;
        if (existing != null) {
            item = new Item(existing.getId(), uid, title, category, description, value, deposit, price,
                    minDays, maxDays, advanceDays, emoji, color, existing.getStatus(),
                    existing.getRentCount(), existing.getRatingSum(), existing.getRatingCount(),
                    flawsNote, purchase, purchasedAt, maintain);
            ItemRepo.update(item);
            itemId = existing.getId();
        } else {
            item = new Item(0, uid, title, category, description, value, deposit, price,
                    minDays, maxDays, advanceDays, emoji, color, "ON_SHELF", 0, 0, 0,
                    flawsNote, purchase, purchasedAt, maintain);
            itemId = ItemRepo.insert(item);
        }

        String photoWarning = null;
        String contentType = req.getContentType();
        if (contentType != null && contentType.toLowerCase().startsWith("multipart/")) {
            List<String> warnings = new ArrayList<String>();
            try {
                for (Part part : req.getParts()) {
                    int slot = photoSlot(part.getName());
                    if (slot < 0 || part.getSize() <= 0) {
                        continue;
                    }
                    try {
                        if (existing != null) {
                            PhotoService.replaceItemPhoto(itemId, part, slot);
                        } else {
                            PhotoService.saveItemPhoto(itemId, part, slot);
                        }
                        replacedPhotos++;
                    } catch (BookingService.BizException ex) {
                        warnings.add(ANGLE_LABELS[slot] + "：" + ex.getMessage());
                    }
                }
            } catch (Exception ex) {
                warnings.add("照片解析失败或单张/总大小超限（单张≤5MB、最多 8 张）");
            }
            if (!warnings.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < warnings.size() && i < 4; i++) {
                    if (i > 0) {
                        sb.append("；");
                    }
                    sb.append(warnings.get(i));
                }
                photoWarning = sb.toString();
            }
        }
        boolean hasFront = false;
        for (ItemPhoto ph : ItemPhotoRepo.byItem(itemId)) {
            if (ph.getSortNo() == 0) {
                hasFront = true;
                break;
            }
        }
        if (!hasFront) {
            if (existing == null) {
                com.campusrent.db.Db.update("DELETE FROM items WHERE id = ?", itemId);
            }
            String reason = photoWarning == null ? "没有收到实拍照片" : "照片上传失败：" + photoWarning;
            if (existing == null) {
                Web.flash(req.getSession(), "error", reason + "。发布未完成，请重新选择照片后再发布（至少上传 ①正面；多视角 3D 需要 ①正面 ②背面 ③左侧 ④右侧 四张齐全）。");
                Web.redirect(req, resp, "/publish");
            } else {
                Web.flash(req.getSession(), "error", reason + "。至少需要保留/上传 ①正面 照片，修改未完成。");
                Web.redirect(req, resp, "/publish?id=" + itemId);
            }
            return;
        }

        if (existing != null) {
            com.campusrent.db.Db.update("DELETE FROM item_accessories WHERE item_id = ?", itemId);
        }
        String raw = Web.param(req, "accessories");
        if (!raw.isEmpty()) {
            for (String line : raw.split("\\r?\\n")) {
                String[] parts = line.split("\\|");
                String name = parts[0].trim();
                if (name.isEmpty()) {
                    continue;
                }
                int penalty = parts.length > 1 ? Math.max(0, Dicts.toCents(parts[1])) : 0;
                com.campusrent.db.Db.insert(
                        "INSERT INTO item_accessories(item_id, name, penalty_cents) VALUES(?,?,?)",
                        itemId, name, penalty);
            }
        }
        int photoCount = ItemPhotoRepo.count(itemId);
        boolean started3d = false;
        if (want3d) {
            if (existing != null && Model3dService.isRunning(itemId)) {
                started3d = true;
            } else {
                started3d = Model3dService.start(ItemRepo.findById(itemId));
            }
        }
        if (existing != null) {
            String msg = "修改已保存！「" + title + "」的资料已更新。"
                    + (replacedPhotos > 0 ? "已替换 " + replacedPhotos + " 个角度的照片。" : "未更换照片。")
                    + (photoWarning == null ? "" : "（部分照片未上传：" + photoWarning + "）");
            if (want3d) {
                msg += started3d ? " 3D 模型正在后台重建，完成后页面会自动刷新。"
                        : " 3D 模型未启动，可在物品页重试。";
            }
            Audit.log(req, "ITEM_UPDATE", "ITEM", itemId,
                    "编辑物品「" + title + "」，替换照片 " + replacedPhotos + " 张"
                            + (want3d ? "，发起 3D 重建" : ""));
            Web.flash(req.getSession(), "success", msg);
        } else {
            String msg = "发布成功！「" + title + "」已上架，等待第一位租客。"
                    + (photoWarning == null ? "" : "（部分照片未上传：" + photoWarning + "）");
            if (want3d) {
                msg += started3d ? " 3D 模型正在后台重建（①→④ 四个角度齐全时优先多视角 AI 重建，缺角度则用正面单图；失败自动回退），完成后页面会自动刷新。"
                        : " 3D 模型未启动，可在物品页重试。";
            }
            Audit.log(req, "ITEM_CREATE", "ITEM", itemId,
                    "发布物品「" + title + "」，照片 " + photoCount + " 张"
                            + (want3d ? "，发起 3D 重建" : ""));
            Web.flash(req.getSession(), "success", msg);
        }
        Web.redirect(req, resp, "/item?id=" + itemId);
    }

    /** 发布者事后也可以选择为物品补生成 3D 展示。 */
    private void generateModel(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        long uid = Web.uid(req);
        Item item = ItemRepo.findById(id);
        if (item == null || item.getOwnerId() != uid || "DELETED".equals(item.getStatus())) {
            Web.flash(req.getSession(), "error", "无权为该物品生成 3D 展示");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        if (item.isModelReady() || item.isModelDemo()) {
            Web.flash(req.getSession(), "success", "这件物品已经有 3D 展示了。");
            Web.redirect(req, resp, "/item?id=" + id);
            return;
        }
        if (item.isModelGenerating() || Model3dService.isRunning(id)) {
            Web.flash(req.getSession(), "success", "3D 模型正在生成中，请稍候。");
            Web.redirect(req, resp, "/item?id=" + id);
            return;
        }
        if (ItemPhotoRepo.count(id) <= 0) {
            Web.flash(req.getSession(), "error", "还没有收到实拍照片。请先上传照片（≥4 个视角走多视角重建，少于 4 张用第 1 张单图重建）。");
            Web.redirect(req, resp, "/item?id=" + id);
            return;
        }
        boolean started = Model3dService.start(item);
        if (started) {
            Audit.log(req, "ITEM_3D", "ITEM", id, "发起 3D 重建，照片 " + ItemPhotoRepo.count(id) + " 张");
            Web.flash(req.getSession(), "success", "3D 重建已开始：≥4 个视角优先多视角 AI 重建（失败自动回退轮廓重建），<4 张用第 1 张单图重建；完成后页面会自动刷新。");
        } else {
            Web.flash(req.getSession(), "error", "3D 重建未能启动，请检查本机推理环境或稍后重试。");
        }
        Web.redirect(req, resp, "/item?id=" + id);
    }

    /** 删除物品：软删除，保留历史订单；有进行中订单时禁止删除。 */
    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        long uid = Web.uid(req);
        Item item = ItemRepo.findById(id);
        if (item == null || item.getOwnerId() != uid || "DELETED".equals(item.getStatus())) {
            Web.flash(req.getSession(), "error", "无权删除该物品，或它已经被删除。");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        int active = (int) com.campusrent.db.Db.count(
                "SELECT COUNT(*) FROM orders WHERE item_id = ? AND status NOT IN ('COMPLETED', 'CANCELLED')", id);
        if (active > 0) {
            Web.flash(req.getSession(), "error", "这件物品还有 " + active + " 笔进行中的订单，完成或取消后才能删除。");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        com.campusrent.db.Db.update("UPDATE items SET status = 'DELETED' WHERE id = ? AND owner_id = ?", id, uid);
        if (item.isModelReady()) {
            File model = Model3dService.resolveModelFile(item);
            if (model != null) {
                model.delete();
            }
        }
        Audit.log(req, "ITEM_DELETE", "ITEM", id, "删除物品「" + item.getTitle() + "」");
        Web.flash(req.getSession(), "success", "已删除「" + item.getTitle() + "」。已完成的历史订单仍保留，物品不会再出现在广场和「我的物品」中。");
        Web.redirect(req, resp, "/my-items");
    }

    private void viewModel(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        Item item = ItemRepo.findById(id);
        File file = Model3dService.resolveModelFile(item);
        if (file == null) {
            resp.sendError(404);
            return;
        }
        resp.setContentType("model/gltf-binary");
        resp.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
        resp.setHeader("Cache-Control", "no-store");
        resp.setContentLength((int) file.length());
        try (OutputStream out = resp.getOutputStream(); FileInputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
        }
    }

    private void modelStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        Item item = ItemRepo.findById(id);
        if (item == null) {
            resp.sendError(404);
            return;
        }
        if (Model3dService.resetIfStale(item)) {
            item = ItemRepo.findById(id);
        }
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write("{\"status\":\"" + item.getModel3dStatus() + "\",\"ready\":" + item.isModelReady() + "}");
    }

    private void uploadPhoto(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long itemId = Web.longParam(req, "id", 0);
        Item item = ItemRepo.findById(itemId);
        if (item == null || item.getOwnerId() != Web.uid(req)) {
            Web.flash(req.getSession(), "error", "无权为该物品上传照片");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        try {
            Part part = req.getPart("file");
            boolean[] used = new boolean[8];
            for (ItemPhoto ph : ItemPhotoRepo.byItem(itemId)) {
                if (ph.getSortNo() >= 0 && ph.getSortNo() < 8) {
                    used[ph.getSortNo()] = true;
                }
            }
            int slot = 0;
            while (slot < 8 && used[slot]) {
                slot++;
            }
            if (slot >= 8) {
                Web.flash(req.getSession(), "error", "已经上传了 8 个角度的照片，无法再追加；如需替换请先删除旧物品后重新发布。");
                Web.redirect(req, resp, "/item?id=" + itemId);
                return;
            }
            PhotoService.saveItemPhoto(itemId, part, slot);
            Audit.log(req, "ITEM_PHOTO", "ITEM", itemId, "补传照片到「" + ANGLE_LABELS[slot] + "」");
            Web.flash(req.getSession(), "success", "照片已上传到「" + ANGLE_LABELS[slot] + "」角度，并自动生成缩略图。");
        } catch (Exception ex) {
            Web.flash(req.getSession(), "error", ex.getMessage() == null ? "上传失败" : ex.getMessage());
        }
        Web.redirect(req, resp, "/item?id=" + itemId);
    }

    private void viewPhoto(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        ItemPhoto photo = ItemPhotoRepo.findById(id);
        if (photo == null) {
            resp.sendError(404);
            return;
        }
        boolean thumb = "thumb".equals(Web.param(req, "s")) || "1".equals(Web.param(req, "s"));
        File file = PhotoService.resolveItemPhoto(photo.getItemId(), photo.getFileName(), thumb);
        if (file == null) {
            resp.sendError(404);
            return;
        }
        resp.setHeader("Content-Type", "image/jpeg");
        resp.setHeader("Cache-Control", "private, max-age=3600");
        try (OutputStream out = resp.getOutputStream(); FileInputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
        }
    }

    private void toggle(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        long uid = Web.uid(req);
        Item item = ItemRepo.findById(id);
        if (item == null || item.getOwnerId() != uid || "DELETED".equals(item.getStatus())) {
            Web.flash(req.getSession(), "error", "无权操作该物品");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        String next = item.isOnShelf() ? "OFF_SHELF" : "ON_SHELF";
        ItemRepo.updateStatus(id, uid, next);
        Audit.log(req, "ITEM_TOGGLE", "ITEM", id, ("ON_SHELF".equals(next) ? "重新上架" : "下架") + "物品「" + item.getTitle() + "」");
        Web.flash(req.getSession(), "success", item.isOnShelf() ? "已下架" : "已重新上架");
        Web.redirect(req, resp, "/my-items");
    }

    private void block(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = Web.longParam(req, "id", 0);
        long uid = Web.uid(req);
        Item item = ItemRepo.findById(id);
        if (item == null || item.getOwnerId() != uid || "DELETED".equals(item.getStatus())) {
            Web.flash(req.getSession(), "error", "无权操作该物品");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        LocalDate start = Dates.parse(Web.param(req, "start"));
        LocalDate end = Dates.parse(Web.param(req, "end"));
        if (start == null || end == null) {
            Web.flash(req.getSession(), "error", "请选择不可租的起止日期");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        if (end.isBefore(start)) {
            LocalDate t = start;
            start = end;
            end = t;
        }
        if (start.isBefore(LocalDate.now())) {
            Web.flash(req.getSession(), "error", "不能锁定已经过去的日期");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        long conflict = com.campusrent.db.Db.count("SELECT COUNT(*) FROM availability_blocks "
                + "WHERE item_id = ? AND start_date <= ? AND end_date >= ?",
                id, Dates.format(end), Dates.format(start));
        if (conflict > 0) {
            Web.flash(req.getSession(), "error", "该时段已有租借订单或已锁定，不能重复占用");
            Web.redirect(req, resp, "/my-items");
            return;
        }
        ItemRepo.addBlock(id, start, end, "BLOCKED", null, Web.param(req, "note"));
        Audit.log(req, "ITEM_BLOCK", "ITEM", id,
                "锁定不可租日期 " + Dates.format(start) + " 至 " + Dates.format(end) + "，备注：" + Web.param(req, "note"));
        Web.flash(req.getSession(), "success", "已锁定 " + Dates.format(start) + " 至 " + Dates.format(end) + " 不可租");
        Web.redirect(req, resp, "/my-items");
    }

    private void unblock(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long blockId = Web.longParam(req, "blockId", 0);
        long id = Web.longParam(req, "id", 0);
        Item item = ItemRepo.findById(id);
        if (item != null && item.getOwnerId() == Web.uid(req)) {
            ItemRepo.deleteBlock(blockId, id);
            Audit.log(req, "ITEM_UNBLOCK", "ITEM", id, "解除日期锁定 #" + blockId);
            Web.flash(req.getSession(), "success", "已解除锁定");
        }
        Web.redirect(req, resp, "/my-items");
    }
}
