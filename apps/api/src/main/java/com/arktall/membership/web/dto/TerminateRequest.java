package com.arktall.membership.web.dto;

import com.arktall.membership.EndReason;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record TerminateRequest(@NotNull LocalDate endDate, @NotNull EndReason endReason) {
}
