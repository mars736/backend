package edu.t43.dto;

import java.time.LocalDateTime;

public class ItemQuery extends PageQuery {
    public boolean manage;
    public String itemName;
    public Long categoryId;
    public Long storageId;
    public String foundLocation;
    public LocalDateTime startTime;
    public LocalDateTime endTime;
    public Integer status;

    public ItemQuery(int pageNum, int pageSize) {
        super(pageNum, pageSize);
    }
}
