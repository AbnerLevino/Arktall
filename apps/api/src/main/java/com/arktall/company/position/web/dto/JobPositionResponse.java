package com.arktall.company.position.web.dto;

import java.util.UUID;

public record JobPositionResponse(UUID id, String name, String family) {
}
