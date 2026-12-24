package edu.t43.dto;

public class ReviewQuery extends PageQuery {
    public String tab;

    public ReviewQuery(int pageNum, int pageSize) {
        super(pageNum, pageSize);
    }
}
