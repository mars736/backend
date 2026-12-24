package edu.t43.entity;

import java.time.LocalDateTime;

public class LostItem {
    public Long id;
    public String itemName;
    public Long categoryId;
    public Long storageId;
    public String foundLocation;
    public LocalDateTime foundTime;
    public String description;
    public String hiddenFeature;
    public String imageUrl;
    public Integer status;
    public Long operatorId;
}
