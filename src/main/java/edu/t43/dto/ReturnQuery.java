package edu.t43.dto;

public class ReturnQuery extends PageQuery {
    public Long claimId;

    public ReturnQuery(int pageNum, int pageSize) {
        super(pageNum, pageSize);
    }
}
