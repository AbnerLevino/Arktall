package com.arktall.membership.record;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Dados sensíveis isolados (V20, LGPD art. 5º, II). Leitura só por HR/ADMIN, sempre auditada. */
@Entity
@Table(name = "employee_sensitive_data")
public class EmployeeSensitiveData {

    @Id
    UUID id;
    @Column(name = "company_id", nullable = false)
    UUID companyId;
    @Column(name = "membership_id", nullable = false)
    UUID membershipId;
    @Column(name = "race_color")
    String raceColor;
    @Column(name = "has_disability")
    Boolean hasDisability;
    @Column(name = "disability_type")
    String disabilityType;
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    protected EmployeeSensitiveData() {
    }

    EmployeeSensitiveData(UUID companyId, UUID membershipId, Instant now) {
        this.id = UUID.randomUUID();
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.updatedAt = now;
    }

    public String getRaceColor() {
        return raceColor;
    }

    public Boolean getHasDisability() {
        return hasDisability;
    }

    public String getDisabilityType() {
        return disabilityType;
    }
}
