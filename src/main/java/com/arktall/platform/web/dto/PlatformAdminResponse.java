package com.arktall.platform.web.dto;

import java.time.Instant;
import java.util.UUID;

public record PlatformAdminResponse(UUID id, UUID personId, UUID grantedBy, Instant grantedAt) {
}
