package com.arktall.membership.invite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Convite por link (V11, DEC-RH-67). Guarda só o hash do token. */
@Entity
@Table(name = "company_invite")
public class CompanyInvite {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitePurpose purpose;

    @Column(name = "subject_id")
    private UUID subjectId;

    @Column(name = "invitee_email", nullable = false, length = 254)
    private String inviteeEmail;

    @Column(name = "invitee_name", length = 150)
    private String inviteeName;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "used_by_membership_id")
    private UUID usedByMembershipId;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by_membership_id")
    private UUID revokedByMembershipId;

    protected CompanyInvite() {
    }

    public CompanyInvite(UUID id, UUID companyId, String tokenHash, InvitePurpose purpose, UUID subjectId,
                         String inviteeEmail, String inviteeName, UUID createdByMembershipId, Instant createdAt,
                         Instant expiresAt) {
        this.id = id;
        this.companyId = companyId;
        this.tokenHash = tokenHash;
        this.purpose = purpose;
        this.subjectId = subjectId;
        this.inviteeEmail = inviteeEmail;
        this.inviteeName = inviteeName;
        this.createdByMembershipId = createdByMembershipId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public InviteState stateAt(Instant now) {
        if (usedAt != null) {
            return InviteState.USED;
        }
        if (revokedAt != null) {
            return InviteState.REVOKED;
        }
        return now.isBefore(expiresAt) ? InviteState.VALID : InviteState.EXPIRED;
    }

    public boolean isOpen() {
        return usedAt == null && revokedAt == null;
    }

    public void markUsed(UUID membershipId, Instant now) {
        this.usedAt = now;
        this.usedByMembershipId = membershipId;
    }

    public void revoke(UUID byMembershipId, Instant now) {
        this.revokedAt = now;
        this.revokedByMembershipId = byMembershipId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public InvitePurpose getPurpose() {
        return purpose;
    }

    public UUID getSubjectId() {
        return subjectId;
    }

    public String getInviteeEmail() {
        return inviteeEmail;
    }

    public String getInviteeName() {
        return inviteeName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public UUID getUsedByMembershipId() {
        return usedByMembershipId;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public enum InviteState {
        VALID, EXPIRED, USED, REVOKED
    }
}
