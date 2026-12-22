package com.campusrent.model;

import com.campusrent.util.Dicts;

public class Dispute {

    private final long id;
    private final long orderId;
    private final long renterId;
    private final String reason;
    private final String evidence;
    private final String status;
    private final String resolution;
    private final String createdAt;

    private String orderNo = "";
    private String itemTitle = "";
    private String renterName = "";

    public Dispute(long id, long orderId, long renterId, String reason, String evidence,
                   String status, String resolution, String createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.renterId = renterId;
        this.reason = reason;
        this.evidence = evidence;
        this.status = status;
        this.resolution = resolution;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getOrderId() { return orderId; }
    public long getRenterId() { return renterId; }
    public String getReason() { return reason; }
    public String getEvidence() { return evidence; }
    public String getStatus() { return status; }
    public String getResolution() { return resolution; }
    public String getCreatedAt() { return createdAt; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public String getRenterName() { return renterName; }
    public void setRenterName(String renterName) { this.renterName = renterName; }

    public boolean isOpen() { return "OPEN".equals(status); }
    public boolean isUpheld() { return "UPHELD".equals(status); }
    public String getStatusText() { return Dicts.disputeStatusText(status); }
    public String getStatusCss() { return Dicts.disputeStatusCss(status); }
}
