package edu.t43.dto;

public class ClaimQuery extends PageQuery {
    public long studentId;
    public Integer status;

    public ClaimQuery(int pageNum, int pageSize) {
        super(pageNum, pageSize);
    }
}
