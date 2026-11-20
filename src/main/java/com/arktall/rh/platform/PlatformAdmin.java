package com.arktall.rh.platform;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "platform_admin")
public class PlatformAdmin {

    @Id
    private UUID id;

    @Column(name = "person_id", nullable = false, unique = true)
    private UUID personId;

    @Column(name = "granted_by", nullable = false)
    private UUID grantedBy;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected PlatformAdmin() {
    }

    public PlatformAdmin(UUID id, UUID personId, UUID grantedBy, Instant grantedAt) {
        this.id = id;
        this.personId = personId;
        this.grantedBy = grantedBy;
        this.grantedAt = grantedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPersonId() {
        return personId;
    }

    public UUID getGrantedBy() {
        return grantedBy;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public boolean isActive() {
        return revokedAt == null;
    }

    public void revoke(Instant now) {
        this.revokedAt = now;
    }

    public void reactivate(UUID grantedBy, Instant now) {
        this.grantedBy = grantedBy;
        this.grantedAt = now;
        this.revokedAt = null;
    }
}
