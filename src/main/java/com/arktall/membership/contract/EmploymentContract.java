package com.arktall.membership.contract;

import com.arktall.membership.membership.EndReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Uma vigência de contrato de um vínculo (V10, DEC-RH-53). Fecha, nunca é reescrita. */
@Entity
@Table(name = "employment_contract")
public class EmploymentContract {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "membership_id", nullable = false)
    private UUID membershipId;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Column(name = "job_title", length = 150)
    private String jobTitle;

    @Column(name = "salary_amount", precision = 12, scale = 2)
    private BigDecimal salaryAmount;

    @Column(name = "weekly_hours", precision = 4, scale = 1)
    private BigDecimal weeklyHours;

    @Column(name = "contract_value", precision = 12, scale = 2)
    private BigDecimal contractValue;

    @Column(name = "planned_end_date")
    private LocalDate plannedEndDate;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", length = 30)
    private EndReason endReason;

    @Column(name = "created_by_membership_id")
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EmploymentContract() {
    }

    public EmploymentContract(UUID id, UUID companyId, UUID membershipId, ContractTerms terms, LocalDate validFrom,
                              UUID createdByMembershipId, Instant createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.employmentType = terms.employmentType();
        this.jobTitle = terms.jobTitle();
        this.salaryAmount = terms.salaryAmount();
        this.weeklyHours = terms.weeklyHours();
        this.contractValue = terms.contractValue();
        this.plannedEndDate = terms.plannedEndDate();
        this.validFrom = validFrom;
        this.createdByMembershipId = createdByMembershipId;
        this.createdAt = createdAt;
    }

    public void close(LocalDate validTo, EndReason endReason) {
        this.validTo = validTo;
        this.endReason = endReason;
    }

    public boolean isCurrent() {
        return validTo == null;
    }

    public ContractTerms terms() {
        return new ContractTerms(employmentType, jobTitle, salaryAmount, weeklyHours, contractValue, plannedEndDate);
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

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public BigDecimal getSalaryAmount() {
        return salaryAmount;
    }

    public BigDecimal getWeeklyHours() {
        return weeklyHours;
    }

    public BigDecimal getContractValue() {
        return contractValue;
    }

    public LocalDate getPlannedEndDate() {
        return plannedEndDate;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public EndReason getEndReason() {
        return endReason;
    }

    public UUID getCreatedByMembershipId() {
        return createdByMembershipId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
