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

    @Column(name = "person_id", nullable = false)
    private UUID personId;

    @Column(name = "granted_by", nullable = false)
    private UUID grantedBy;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by")
    private UUID revokedBy;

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

    public UUID getRevokedBy() {
        return revokedBy;
    }

    public boolean isActive() {
        return revokedAt == null;
    }

    /**
     * Encerra esta concessão. Não existe reativação: reconceder cria uma concessão nova (DEC-RH-19), para que o
     * histórico desta continue intacto.
     */
    public void revoke(UUID revokedBy, Instant now) {
        this.revokedAt = now;
        this.revokedBy = revokedBy;
    }
}
