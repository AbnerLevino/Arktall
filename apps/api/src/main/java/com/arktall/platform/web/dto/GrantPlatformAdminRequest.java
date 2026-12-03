package com.arktall.platform.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrantPlatformAdminRequest(@NotNull UUID personId) {
}
