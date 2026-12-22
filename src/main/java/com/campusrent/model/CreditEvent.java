package com.campusrent.model;

public class CreditEvent {

    private final long id;
    private final int delta;
    private final String reason;
    private final Long refOrderId;
    private final String createdAt;

    public CreditEvent(long id, int delta, String reason, Long refOrderId, String createdAt) {
        this.id = id;
        this.delta = delta;
        this.reason = reason;
        this.refOrderId = refOrderId;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public int getDelta() { return delta; }
    public String getReason() { return reason; }
    public Long getRefOrderId() { return refOrderId; }
    public String getCreatedAt() { return createdAt; }

    public boolean isPositive() { return delta >= 0; }
    public String getDeltaText() { return (delta >= 0 ? "+" : "") + delta; }
}
