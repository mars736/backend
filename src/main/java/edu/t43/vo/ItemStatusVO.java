package edu.t43.vo;

public class ItemStatusVO {
    public long itemId;
    public int status;

    public ItemStatusVO() {
    }

    public ItemStatusVO(long itemId, int status) {
        this.itemId = itemId;
        this.status = status;
    }
}
