package com.campusrent.model;

public class ItemPhoto {

    private final long id;
    private final long itemId;
    private final String fileName;
    private final int sortNo;

    public ItemPhoto(long id, long itemId, String fileName, int sortNo) {
        this.id = id;
        this.itemId = itemId;
        this.fileName = fileName;
        this.sortNo = sortNo;
    }

    public long getId() { return id; }
    public long getItemId() { return itemId; }
    public String getFileName() { return fileName; }
    public int getSortNo() { return sortNo; }
}
