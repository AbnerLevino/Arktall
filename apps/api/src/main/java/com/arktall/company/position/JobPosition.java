package com.arktall.company.position;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Cargo da empresa (V23, DEC-RH-100): lista simples para o dropdown; a família só agrupa. */
@Entity
@Table(name = "job_position")
public class JobPosition {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 80)
    private String family;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected JobPosition() {
    }

    JobPosition(UUID id, UUID companyId, String name, String family, UUID createdBy, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.family = family;
        this.active = true;
        this.createdByMembershipId = createdBy;
        this.createdAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getFamily() {
        return family;
    }

    public boolean isActive() {
        return active;
    }
}
