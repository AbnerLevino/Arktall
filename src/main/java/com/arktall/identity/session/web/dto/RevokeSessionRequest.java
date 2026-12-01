package com.arktall.identity.session.web.dto;

import jakarta.validation.constraints.NotBlank;

public record RevokeSessionRequest(@NotBlank String refreshToken) {
}
