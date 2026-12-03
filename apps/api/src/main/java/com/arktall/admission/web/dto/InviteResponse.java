package com.arktall.admission.web.dto;

import com.arktall.membership.invite.CompanyInvite;

import java.time.Instant;

public record InviteResponse(CompanyInvite.InviteState state, Instant createdAt, Instant expiresAt,
                             Instant usedAt) {
}
