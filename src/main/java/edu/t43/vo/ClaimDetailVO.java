package edu.t43.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public class ClaimDetailVO extends ClaimSummaryVO {
    public Long studentId;
    public String claimReason;
    public Integer proofCount;
    public Integer decision;
    public String comment;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String storageName;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String storageAddress;
    public List<ProofVO> proofs;
}
