package com.arktall.identity.session.web.dto;

import java.time.Instant;

public record SessionResponse(String accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
}
