package com.campusrent.model;

import com.campusrent.util.Dicts;

public class Claim {

    private final long id;
    private final long orderId;
    private final long claimantId;
    private final String type;
    private final String reason;
    private final int amountCents;
    private final int recoveredCents;
    private final String status;
    private final String resolution;
    private final String createdAt;

    private String orderNo = "";
    private String itemTitle = "";
    private String claimantName = "";

    public Claim(long id, long orderId, long claimantId, String type, String reason,
                 int amountCents, int recoveredCents, String status, String resolution, String createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.claimantId = claimantId;
        this.type = type;
        this.reason = reason;
        this.amountCents = amountCents;
        this.recoveredCents = recoveredCents;
        this.status = status;
        this.resolution = resolution;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getOrderId() { return orderId; }
    public long getClaimantId() { return claimantId; }
    public String getType() { return type; }
    public String getReason() { return reason; }
    public int getAmountCents() { return amountCents; }
    public int getRecoveredCents() { return recoveredCents; }
    public String getStatus() { return status; }
    public String getResolution() { return resolution; }
    public String getCreatedAt() { return createdAt; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public String getClaimantName() { return claimantName; }
    public void setClaimantName(String claimantName) { this.claimantName = claimantName; }

    public String getAmountText() { return Dicts.yuan(amountCents); }
    public String getRecoveredText() { return Dicts.yuan(recoveredCents); }
    public String getTypeText() { return Dicts.claimTypeText(type); }
    public String getTypeCss() { return "LOST".equals(type) ? "st-danger" : "st-warn"; }
    public boolean isLost() { return "LOST".equals(type); }
    public boolean isOpen() { return "OPEN".equals(status); }
    public String getStatusText() { return Dicts.claimStatusText(status); }
    public String getStatusCss() { return Dicts.claimStatusCss(status); }
}
