package edu.t43.vo;

import java.util.List;

public class ReviewDetailVO extends ReviewSummaryVO {
    public String imageUrl;
    public String hiddenFeature;
    public String claimHint;
    public String claimReason;
    public Integer decision;
    public String comment;
    public List<ProofVO> proofs;
}
