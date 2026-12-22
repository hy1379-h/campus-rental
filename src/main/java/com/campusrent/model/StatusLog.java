package com.campusrent.model;

public class StatusLog {

    private final long id;
    private final String fromStatus;
    private final String toStatus;
    private final String actorName;
    private final String note;
    private final String createdAt;

    public StatusLog(long id, String fromStatus, String toStatus, String actorName, String note, String createdAt) {
        this.id = id;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorName = actorName;
        this.note = note;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public String getActorName() { return actorName; }
    public String getNote() { return note; }
    public String getCreatedAt() { return createdAt; }

    public String getToStatusText() { return com.campusrent.util.Dicts.orderStatusText(toStatus); }
}
