package com.campusrent.model;

import com.campusrent.util.Dicts;

public class Debt {

    private final long id;
    private final long orderId;
    private final long userId;
    private final int amountCents;
    private final String status;
    private final String note;
    private final String createdAt;
    private final String paidAt;

    private String orderNo = "";
    private String userName = "";

    public Debt(long id, long orderId, long userId, int amountCents, String status,
                String note, String createdAt, String paidAt) {
        this.id = id;
        this.orderId = orderId;
        this.userId = userId;
        this.amountCents = amountCents;
        this.status = status;
        this.note = note;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
    }

    public long getId() { return id; }
    public long getOrderId() { return orderId; }
    public long getUserId() { return userId; }
    public int getAmountCents() { return amountCents; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
    public String getCreatedAt() { return createdAt; }
    public String getPaidAt() { return paidAt; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public boolean isOpen() { return "OPEN".equals(status); }
    public String getAmountText() { return Dicts.yuan(amountCents); }
    public String getStatusText() { return Dicts.debtStatusText(status); }
    public String getStatusCss() { return Dicts.debtStatusCss(status); }
}
