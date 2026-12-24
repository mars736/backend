package edu.t43.dto;

import edu.t43.common.Input;

public class PageQuery {
    public int pageNum;//业务页码，给人看的
    public int pageSize;
    public long offset;//起始页偏移量

    public PageQuery(int pageNum, int pageSize) {
        Input.range(pageNum, 1, Integer.MAX_VALUE, "页码");
        Input.range(pageSize, 1, 50, "每页条数");
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.offset = (pageNum - 1L) * pageSize;//计算起始页偏移量
    }
}
