package edu.t43.vo;

public class ClaimStatusVO {
    public long claimId;
    public int status;

    public ClaimStatusVO() {
    }

    public ClaimStatusVO(long claimId, int status) {
        this.claimId = claimId;
        this.status = status;
    }
}
