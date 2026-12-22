package com.campusrent.model;

import com.campusrent.util.Dicts;

public class DepositEntry {

    private final long id;
    private final long userId;
    private final String type;
    private final int amountCents;
    private final Long orderId;
    private final String note;
    private final String createdAt;

    public DepositEntry(long id, long userId, String type, int amountCents,
                        Long orderId, String note, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.type = type;
        this.amountCents = amountCents;
        this.orderId = orderId;
        this.note = note;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getUserId() { return userId; }
    public String getType() { return type; }
    public int getAmountCents() { return amountCents; }
    public Long getOrderId() { return orderId; }
    public String getNote() { return note; }
    public String getCreatedAt() { return createdAt; }

    public String getTypeText() { return Dicts.depositTypeText(type); }
    public String getTypeCss() { return Dicts.depositTypeCss(type); }
    public String getAmountText() { return Dicts.yuan(amountCents); }

    public boolean isInflow() {
        return "DEPOSIT".equals(type) || "UNFREEZE".equals(type);
    }

    public boolean isFreeze() {
        return "HOLD".equals(type);
    }
}
