package com.arktall.identity.me.web.dto;

import com.arktall.company.CompanyStatus;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipType;

import java.util.UUID;

public record MyCompanyResponse(UUID companyId, String legalName, String tradeName, CompanyStatus status,
                                UUID membershipId, MembershipType membershipType, MembershipRole role) {
}
