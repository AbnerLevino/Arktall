package com.arktall.rh.membership.assignment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "membership_assignment")
public class MembershipAssignment {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "membership_id", nullable = false)
    private UUID membershipId;

    @Column(name = "job_title", length = 150)
    private String jobTitle;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "unassigned_at")
    private Instant unassignedAt;

    protected MembershipAssignment() {
    }

    public MembershipAssignment(UUID id, UUID companyId, UUID membershipId, String jobTitle, UUID departmentId,
                                 Instant assignedAt) {
        this.id = id;
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.jobTitle = jobTitle;
        this.departmentId = departmentId;
        this.assignedAt = assignedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public UUID getDepartmentId() {
        return departmentId;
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
