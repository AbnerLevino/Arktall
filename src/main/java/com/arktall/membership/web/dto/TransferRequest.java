package com.arktall.membership.web.dto;

import java.util.UUID;

public record TransferRequest(UUID departmentId, String jobTitle) {
}
