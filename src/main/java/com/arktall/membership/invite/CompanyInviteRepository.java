package com.arktall.membership.invite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyInviteRepository extends JpaRepository<CompanyInvite, UUID> {

    Optional<CompanyInvite> findByTokenHash(String tokenHash);

    List<CompanyInvite> findByCompanyIdAndPurposeAndSubjectIdOrderByCreatedAtDesc(UUID companyId,
                                                                                  InvitePurpose purpose,
                                                                                  UUID subjectId);

    List<CompanyInvite> findByCompanyIdAndPurposeAndUsedAtIsNullAndRevokedAtIsNull(UUID companyId,
                                                                                   InvitePurpose purpose);
}
