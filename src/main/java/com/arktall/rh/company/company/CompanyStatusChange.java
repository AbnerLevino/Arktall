package com.arktall.rh.company.company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Uma mudança de {@code company.status} (DEC-RH-02): de qual status para qual, por quê, quem fez e quando.
 * {@code fromStatus} nulo = linha da criação da empresa.
 * Só acréscimo — não tem setter; uma vez gravada, a linha nunca muda.
 */
@Entity
@Table(name = "company_status_change")
public class CompanyStatusChange {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private CompanyStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private CompanyStatus toStatus;

    @Column(nullable = false, columnDefinition = "text")
    private String reason;

    @Column(name = "changed_by_platform_admin_id", nullable = false)
    private UUID changedByPlatformAdminId;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected CompanyStatusChange() {
    }

    public CompanyStatusChange(UUID id, UUID companyId, CompanyStatus fromStatus, CompanyStatus toStatus,
                               String reason, UUID changedByPlatformAdminId, Instant changedAt) {
        this.id = id;
        this.companyId = companyId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.reason = reason;
        this.changedByPlatformAdminId = changedByPlatformAdminId;
        this.changedAt = changedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public CompanyStatus getFromStatus() {
        return fromStatus;
    }

    public CompanyStatus getToStatus() {
        return toStatus;
    }

    public String getReason() {
        return reason;
    }

    public UUID getChangedByPlatformAdminId() {
        return changedByPlatformAdminId;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
