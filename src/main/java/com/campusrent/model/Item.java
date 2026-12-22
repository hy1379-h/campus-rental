package com.campusrent.model;

import com.campusrent.util.Dicts;

public class Item {

    private final long id;
    private final long ownerId;
    private final String title;
    private final String category;
    private final String description;
    private final int valueCents;
    private final int depositCents;
    private final int pricePerDayCents;
    private final int minDays;
    private final int maxDays;
    private final int advanceDays;
    private final String coverEmoji;
    private final String coverColor;
    private final String flawsNote;
    private final int purchaseCents;
    private final String purchasedAt;
    private final int maintainCents;
    private final String status;
    private final int rentCount;
    private final int ratingSum;
    private final int ratingCount;

    private String ownerName = "";
    private int ownerCredit = 100;
    private int accessoryCount;
    private int photoCount;
    private long coverPhotoId;
    private String model3dStatus = "NONE";
    private String model3dFile = "";

    public Item(long id, long ownerId, String title, String category, String description,
                int valueCents, int depositCents, int pricePerDayCents,
                int minDays, int maxDays, int advanceDays,
                String coverEmoji, String coverColor, String status,
                int rentCount, int ratingSum, int ratingCount, String flawsNote,
            int purchaseCents, String purchasedAt, int maintainCents) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.category = category;
        this.description = description;
        this.valueCents = valueCents;
        this.depositCents = depositCents;
        this.pricePerDayCents = pricePerDayCents;
        this.minDays = minDays;
        this.maxDays = maxDays;
        this.advanceDays = advanceDays;
        this.coverEmoji = coverEmoji;
        this.coverColor = coverColor;
        this.flawsNote = flawsNote;
        this.purchaseCents = purchaseCents;
        this.purchasedAt = purchasedAt;
        this.maintainCents = maintainCents;
        this.status = status;
        this.rentCount = rentCount;
        this.ratingSum = ratingSum;
        this.ratingCount = ratingCount;
    }

    public long getId() { return id; }
    public long getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public int getValueCents() { return valueCents; }
    public int getDepositCents() { return depositCents; }
    public int getPricePerDayCents() { return pricePerDayCents; }
    public int getMinDays() { return minDays; }
    public int getMaxDays() { return maxDays; }
    public int getAdvanceDays() { return advanceDays; }
    public String getCoverEmoji() { return coverEmoji; }

    public String getInitial() {
        String t = title == null ? "" : title.trim();
        return t.isEmpty() ? "易" : t.substring(0, 1);
    }
    public String getCoverColor() { return coverColor; }

    public String getFlawsNote() { return flawsNote == null ? "" : flawsNote; }

    public boolean isHasFlaws() { return flawsNote != null && !flawsNote.trim().isEmpty(); }

    public int getPurchaseCents() { return purchaseCents > 0 ? purchaseCents : valueCents; }
    public int getRawPurchaseCents() { return purchaseCents; }
    public String getPurchasedAt() { return purchasedAt == null ? "" : purchasedAt; }
    public int getMaintainCents() { return maintainCents; }
    public String getPurchaseText() { return getPurchaseCents() > 0 ? Dicts.yuan(getPurchaseCents()) : "未登记"; }
    public boolean isHasPurchasePrice() { return getPurchaseCents() > 0; }

    public boolean isPurchaseInferred() { return purchaseCents <= 0 && valueCents > 0; }

    public String getSafeColor() {
        return coverColor != null && coverColor.matches("#[0-9a-fA-F]{6}") ? coverColor : "#6366f1";
    }
    public String getStatus() { return status; }
    public int getRentCount() { return rentCount; }
    public int getRatingSum() { return ratingSum; }
    public int getRatingCount() { return ratingCount; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public int getOwnerCredit() { return ownerCredit; }
    public void setOwnerCredit(int ownerCredit) { this.ownerCredit = ownerCredit; }
    public int getAccessoryCount() { return accessoryCount; }
    public void setAccessoryCount(int accessoryCount) { this.accessoryCount = accessoryCount; }
    public int getPhotoCount() { return photoCount; }
    public void setPhotoCount(int photoCount) { this.photoCount = photoCount; }
    public long getCoverPhotoId() { return coverPhotoId; }
    public void setCoverPhotoId(long coverPhotoId) { this.coverPhotoId = coverPhotoId; }
    public boolean isHasPhoto() { return coverPhotoId > 0; }

    public String getModel3dStatus() { return model3dStatus == null ? "NONE" : model3dStatus; }
    public void setModel3dStatus(String model3dStatus) { this.model3dStatus = model3dStatus; }
    public String getModel3dFile() { return model3dFile == null ? "" : model3dFile; }
    public void setModel3dFile(String model3dFile) { this.model3dFile = model3dFile; }
    public boolean isModelDemo() { return "DEMO".equals(getModel3dStatus()); }
    public boolean isModelReady() { return "READY".equals(getModel3dStatus()) && !getModel3dFile().isEmpty(); }
    public boolean isModelGenerating() { return "GENERATING".equals(getModel3dStatus()); }
    public boolean isModelFailed() { return "FAILED".equals(getModel3dStatus()); }
    public boolean isHasModel3d() { return isModelDemo() || isModelReady() || isModelGenerating(); }

    public String getPriceText() { return Dicts.yuan(pricePerDayCents); }
    public String getDepositText() { return depositCents == 0 ? "免押金" : Dicts.yuan(depositCents); }
    public String getValueText() { return valueCents == 0 ? "未登记" : Dicts.yuan(valueCents); }
    public boolean isOnShelf() { return "ON_SHELF".equals(status); }
    public String getStatusText() { return Dicts.itemStatusText(status); }
    public String getStatusCss() { return Dicts.itemStatusCss(status); }

    public int getDepreciatedCents() {
        double rate = Math.max(0.5, 1 - 0.03 * rentCount);
        return (int) Math.round(valueCents * rate);
    }

    public String getDepreciatedText() { return Dicts.yuan(getDepreciatedCents()); }

    public double getAvgRating() {
        return ratingCount == 0 ? 0.0 : Math.round(ratingSum * 10.0 / ratingCount) / 10.0;
    }

    public String getRatingText() {
        return ratingCount == 0 ? "暂无评价" : String.valueOf(getAvgRating());
    }

    public String getDepositBadge() {
        return depositCents == 0 ? "信用免押" : "押 " + Dicts.yuan(depositCents);
    }
}
