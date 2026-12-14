package edu.t43.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ClaimForm {
    @NotNull
    public Long itemId;

    @NotBlank
    public String claimReason;
}
