package edu.t43.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public class ItemDetailVO extends ItemSummaryVO {
    public String description;
    public String claimHint;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Long categoryId;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Long storageId;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String hiddenFeature;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public List<TransferVO> transfers;
}
