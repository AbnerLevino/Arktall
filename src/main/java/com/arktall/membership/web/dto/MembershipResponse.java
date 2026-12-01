package com.arktall.membership.web.dto;

import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipType;

import java.time.LocalDate;
import java.util.UUID;

public record MembershipResponse(UUID id, UUID personId, UUID companyId, MembershipType type,
                                  MembershipRole role, UUID departmentId, String jobTitle, LocalDate startDate,
                                  LocalDate endDate) {
}
