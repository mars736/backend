package edu.t43.common;

import edu.t43.dto.PageQuery;
import java.util.List;

public class PageResult<T> {
    public List<T> records;
    public long total;
    public int pageNum;
    public int pageSize;

    public PageResult(List<T> records, long total, PageQuery query) {
        this.records = records;
        this.total = total;
        this.pageNum = query.pageNum;
        this.pageSize = query.pageSize;
    }
}
