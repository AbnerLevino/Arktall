package com.arktall.shared.web.dto;

import java.time.Instant;

public record ApiError(int status, String message, Instant timestamp) {
}
