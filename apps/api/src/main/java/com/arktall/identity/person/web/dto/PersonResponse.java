package com.arktall.identity.person.web.dto;

import java.util.UUID;

public record PersonResponse(UUID id, String email) {
}
