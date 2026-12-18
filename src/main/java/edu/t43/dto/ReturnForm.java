package edu.t43.dto;

import jakarta.validation.constraints.NotNull;

public class ReturnForm {
    @NotNull
    public Long claimId;

    @NotNull
    public Long storageId;

    public String remark;
}
