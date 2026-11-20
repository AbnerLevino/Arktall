package com.arktall.rh.company.department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "department_manager")
public class DepartmentManager {

    @Id
    private UUID id;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "membership_id", nullable = false)
    private UUID membershipId;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "unassigned_at")
    private Instant unassignedAt;

    protected DepartmentManager() {
    }

    public DepartmentManager(UUID id, UUID departmentId, UUID membershipId, UUID companyId, Instant assignedAt) {
        this.id = id;
        this.departmentId = departmentId;
        this.membershipId = membershipId;
        this.companyId = companyId;
        this.assignedAt = assignedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getUnassignedAt() {
        return unassignedAt;
    }

    public boolean isActive() {
        return unassignedAt == null;
    }

    public void close(Instant now) {
        this.unassignedAt = now;
    }
}
