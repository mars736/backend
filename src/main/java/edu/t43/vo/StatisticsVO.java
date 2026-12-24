package edu.t43.vo;

import java.math.BigDecimal;
import java.util.List;

public class StatisticsVO {
    public long itemTotal;
    public List<StatusCountVO> itemCounts;
    public long returned;
    public long rejected;
    public long finished;
    public BigDecimal successRate;
}
