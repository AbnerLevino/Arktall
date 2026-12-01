package com.arktall.identity.me.web.dto;

import java.util.UUID;

public record PersonInfo(UUID id, String name, String email) {
}
