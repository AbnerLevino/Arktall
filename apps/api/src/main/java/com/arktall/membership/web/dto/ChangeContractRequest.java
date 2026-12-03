package com.arktall.membership.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ChangeContractRequest(@NotNull LocalDate effectiveDate,
                                     @NotNull @Valid ContractTermsRequest contract) {
}
