package com.campusrent.model;

import com.campusrent.util.Dicts;

public class OrderPhoto {

    public static final String STAGE_HANDOVER = "HANDOVER";
    public static final String STAGE_PICKUP = "PICKUP";
    public static final String STAGE_RETURN = "RETURN";
    public static final String STAGE_RECEIVE = "RECEIVE";

    private final long id;
    private final long orderId;
    private final String stage;
    private final long uploaderId;
    private final String fileName;
    private final String sha256;
    private final String accessoryName;
    private final String createdAt;

    private String uploaderName = "";

    public OrderPhoto(long id, long orderId, String stage, long uploaderId,
                      String fileName, String sha256, String accessoryName, String createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.stage = stage;
        this.uploaderId = uploaderId;
        this.fileName = fileName;
        this.sha256 = sha256;
        this.accessoryName = accessoryName;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getOrderId() { return orderId; }
    public String getStage() { return stage; }
    public long getUploaderId() { return uploaderId; }
    public String getFileName() { return fileName; }
    public String getSha256() { return sha256; }
    public String getAccessoryName() { return accessoryName; }
    public String getCreatedAt() { return createdAt; }

    public String getUploaderName() { return uploaderName; }
    public void setUploaderName(String uploaderName) { this.uploaderName = uploaderName; }

    public String getStageText() { return Dicts.photoStageText(stage); }
    public String getShortHash() {
        return sha256 == null || sha256.length() < 8 ? "" : sha256.substring(0, 8);
    }
}
