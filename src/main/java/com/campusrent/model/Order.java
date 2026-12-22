package com.campusrent.model;

import com.campusrent.util.Dicts;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Order {

    private final long id;
    private final String orderNo;
    private final long itemId;
    private final long renterId;
    private final long ownerId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final int days;
    private final int rentCents;
    private final int depositCents;
    private final int depositFrozen;
    private final String depositStatus;
    private final String status;
    private final String handoverJson;
    private final LocalDateTime createdAt;

    private String paidAt = "";
    private String payMethod = "";
    private String payTxn = "";

    private int creditUsedCents;

    private String itemTitle = "";
    private String itemEmoji = "📦";
    private String itemColor = "#5b5bd6";
    private long itemCoverPhotoId;
    private String itemCategory = "";
    private String ownerName = "";
    private String renterName = "";
    private String renterStudentNo = "";
    private int renterCredit = 100;

    public Order(long id, String orderNo, long itemId, long renterId, long ownerId,
                 LocalDate startDate, LocalDate endDate, int days, int rentCents,
                 int depositCents, int depositFrozen, String depositStatus, String status,
                 String handoverJson, LocalDateTime createdAt) {
        this.id = id;
        this.orderNo = orderNo;
        this.itemId = itemId;
        this.renterId = renterId;
        this.ownerId = ownerId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.rentCents = rentCents;
        this.depositCents = depositCents;
        this.depositFrozen = depositFrozen;
        this.depositStatus = depositStatus;
        this.status = status;
        this.handoverJson = handoverJson;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public long getItemId() { return itemId; }
    public long getRenterId() { return renterId; }
    public long getOwnerId() { return ownerId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getDays() { return days; }
    public int getRentCents() { return rentCents; }
    public int getDepositCents() { return depositCents; }
    public int getDepositFrozen() { return depositFrozen; }
    public String getDepositStatus() { return depositStatus; }
    public String getStatus() { return status; }
    public String getHandoverJson() { return handoverJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public String getPaidAt() { return paidAt; }
    public void setPaidAt(String paidAt) { this.paidAt = paidAt; }
    public String getPayMethod() { return payMethod; }
    public void setPayMethod(String payMethod) { this.payMethod = payMethod; }
    public String getPayTxn() { return payTxn; }
    public void setPayTxn(String payTxn) { this.payTxn = payTxn; }
    public String getPayMethodText() { return Dicts.payMethodText(payMethod); }

    public int getCreditUsedCents() { return creditUsedCents; }
    public void setCreditUsedCents(int creditUsedCents) { this.creditUsedCents = creditUsedCents; }
    public String getCreditUsedText() { return Dicts.yuan(creditUsedCents); }

    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public String getItemEmoji() { return itemEmoji; }
    public void setItemEmoji(String itemEmoji) { this.itemEmoji = itemEmoji; }
    public String getItemColor() { return itemColor; }
    public void setItemColor(String itemColor) { this.itemColor = itemColor; }
    public long getItemCoverPhotoId() { return itemCoverPhotoId; }
    public void setItemCoverPhotoId(long itemCoverPhotoId) { this.itemCoverPhotoId = itemCoverPhotoId; }
    public boolean isHasItemPhoto() { return itemCoverPhotoId > 0; }
    public String getItemCategory() { return itemCategory; }
    public void setItemCategory(String itemCategory) { this.itemCategory = itemCategory; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getRenterName() { return renterName; }
    public void setRenterName(String renterName) { this.renterName = renterName; }
    public String getRenterStudentNo() { return renterStudentNo; }
    public void setRenterStudentNo(String renterStudentNo) { this.renterStudentNo = renterStudentNo; }
    public int getRenterCredit() { return renterCredit; }
    public void setRenterCredit(int renterCredit) { this.renterCredit = renterCredit; }

    public boolean isPendingPay() { return "PENDING_PAY".equals(status); }
    public boolean isPendingOwner() { return "PENDING_OWNER".equals(status); }
    public boolean isPendingPickup() { return "PENDING_PICKUP".equals(status); }
    public boolean isInUse() { return "IN_USE".equals(status); }
    public boolean isPendingAccept() { return "PENDING_ACCEPT".equals(status); }
    public boolean isCompleted() { return "COMPLETED".equals(status); }
    public boolean isCancelled() { return "CANCELLED".equals(status); }
    public boolean isClaiming() { return "CLAIMING".equals(status); }
    public boolean isOverdue() { return "OVERDUE".equals(status); }

    public boolean isActive() {
        return !isCompleted() && !isCancelled();
    }

    public String getStatusText() { return Dicts.orderStatusText(status); }
    public String getStatusCss() { return Dicts.orderStatusCss(status); }

    public String getRentText() { return Dicts.yuan(rentCents); }
    public String getDepositText() { return depositFrozen == 0 ? "免押金" : Dicts.yuan(depositFrozen); }
    public String getDepositDueText() { return Dicts.yuan(depositCents); }
    public String getTotalText() { return Dicts.yuan(rentCents + depositFrozen); }

    public int getPayableTotalCents() {
        return rentCents + (isPendingPay() ? depositCents : depositFrozen);
    }

    public String getPayableTotalText() { return Dicts.yuan(getPayableTotalCents()); }
    public String getRangeText() {
        return startDate.toString() + " 至 " + endDate.toString();
    }

    public long getDaysLeft() {
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }
}
