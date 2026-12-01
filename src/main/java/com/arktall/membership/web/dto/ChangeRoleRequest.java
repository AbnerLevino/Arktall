package com.arktall.membership.web.dto;

import com.arktall.membership.MembershipRole;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull MembershipRole role) {
}
