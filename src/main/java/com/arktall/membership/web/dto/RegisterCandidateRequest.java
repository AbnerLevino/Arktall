package com.arktall.membership.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RegisterCandidateRequest(@NotNull UUID personId) {
}
