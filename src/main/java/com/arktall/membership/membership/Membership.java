package com.arktall.membership.membership;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "membership")
public class Membership {

    @Id
    private UUID id;

    @Column(name = "person_id", nullable = false)
    private UUID personId;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipType type;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MembershipRole role;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(name = "job_title", length = 150)
    private String jobTitle;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Membership() {
    }

    public Membership(UUID id, UUID personId, UUID companyId, MembershipType type, MembershipRole role,
                       UUID departmentId, String jobTitle, LocalDate startDate, Instant createdAt) {
        this.id = id;
        this.personId = personId;
        this.companyId = companyId;
        this.type = type;
        this.role = role;
        this.departmentId = departmentId;
        this.jobTitle = jobTitle;
        this.startDate = startDate;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPersonId() {
        return personId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public MembershipType getType() {
        return type;
    }

    public MembershipRole getRole() {
        return role;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isActive() {
        return endDate == null;
    }

    public boolean isEmployee() {
        return type == MembershipType.EMPLOYEE;
    }

    public void hire(MembershipRole role, UUID departmentId, String jobTitle, LocalDate startDate, Instant now) {
        this.type = MembershipType.EMPLOYEE;
        this.role = role;
        this.departmentId = departmentId;
        this.jobTitle = jobTitle;
        this.startDate = startDate;
        this.updatedAt = now;
    }

    public void changeRole(MembershipRole newRole, Instant now) {
        this.role = newRole;
        this.updatedAt = now;
    }

    /** Espelho do cargo do contrato em vigor (a fonte da verdade é o {@code employment_contract}, DA-01). */
    public void mirrorJobTitle(String jobTitle, Instant now) {
        this.jobTitle = jobTitle;
        this.updatedAt = now;
    }

    public void assignTo(UUID newDepartmentId, String newJobTitle, Instant now) {
        this.departmentId = newDepartmentId;
        this.jobTitle = newJobTitle;
        this.updatedAt = now;
    }

    /** Encerra o vínculo. O motivo fica no contrato que se fecha junto ({@code employment_contract}). */
    public void terminate(LocalDate endDate, Instant now) {
        this.endDate = endDate;
        this.updatedAt = now;
    }
}
