package com.arktall.admission;

import com.arktall.membership.contract.EmploymentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Turma (V24, DEC-RH-101): amarra várias admissões contratadas de uma vez. */
@Entity
@Table(name = "admission_group")
public class AdmissionGroup {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AdmissionGroup() {
    }

    AdmissionGroup(UUID id, UUID companyId, String name, EmploymentType employmentType, LocalDate startDate,
                   UUID createdBy, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.employmentType = employmentType;
        this.startDate = startDate;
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

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }
}
