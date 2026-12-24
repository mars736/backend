package edu.t43.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public class ClaimDetailVO extends ClaimSummaryVO {//多表联查的产物
    public Long studentId;
    public String claimReason;
    public Integer proofCount;
    public Integer decision;//审核决定
    public String comment;//审核意见
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String storageName;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String storageAddress;
    public List<ProofVO> proofs;//补充说明可能有多条
}
