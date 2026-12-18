package edu.t43.dto;

import jakarta.validation.constraints.NotNull;

public class TransferForm {
    @NotNull
    public Long fromStorageId;

    @NotNull
    public Long toStorageId;

    public String remark;
}
