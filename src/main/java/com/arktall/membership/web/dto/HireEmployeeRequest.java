package com.arktall.membership.web.dto;

import com.arktall.membership.MembershipRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record HireEmployeeRequest(@NotNull UUID personId, @NotNull MembershipRole role, UUID departmentId,
                                   @NotNull LocalDate startDate, @NotNull @Valid ContractTermsRequest contract) {
}
