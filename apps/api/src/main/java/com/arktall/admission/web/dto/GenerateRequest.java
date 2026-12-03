package com.arktall.admission.web.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record GenerateRequest(java.util.Set<UUID> itemIds, @Size(max = 1000) String equipmentDescription) {
}
