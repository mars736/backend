package edu.t43.vo;

public class NoticeVO {
    public long noticeId;
    public long itemId;
    public int status;

    public NoticeVO() {
    }

    public NoticeVO(long noticeId, long itemId, int status) {
        this.noticeId = noticeId;
        this.itemId = itemId;
        this.status = status;
    }
}
