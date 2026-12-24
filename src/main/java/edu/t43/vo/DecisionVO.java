package edu.t43.vo;

public class DecisionVO {
    public long claimId;
    public int status;
    public int itemStatus;

    public DecisionVO() {
    }

    public DecisionVO(long claimId, int status, int itemStatus) {
        this.claimId = claimId;
        this.status = status;
        this.itemStatus = itemStatus;
    }
}
