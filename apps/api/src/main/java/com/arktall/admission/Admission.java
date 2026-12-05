package com.arktall.admission;

import com.arktall.company.position.JobLevel;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Uma admissão (V19). Mudança de estado só pela {@link AdmissionStateMachine}. */
@Entity
@Table(name = "admission")
public class Admission {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "membership_id")
    private UUID membershipId;

    @Column(name = "invitee_name", nullable = false, length = 150)
    private String inviteeName;

    @Column(name = "invitee_email", nullable = false, length = 254)
    private String inviteeEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AdmissionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Column(name = "job_position_id")
    private UUID jobPositionId;

    @Column(name = "group_id")
    private UUID groupId;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_level", length = 20)
    private JobLevel jobLevel;

    @Column(name = "job_title", length = 150)
    private String jobTitle;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(name = "manager_membership_id")
    private UUID managerMembershipId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "salary_amount", precision = 12, scale = 2)
    private BigDecimal salaryAmount;

    @Column(name = "weekly_hours", precision = 4, scale = 1)
    private BigDecimal weeklyHours;

    @Column(name = "contract_value", precision = 12, scale = 2)
    private BigDecimal contractValue;

    @Column(name = "first_day_notes", length = 1000)
    private String firstDayNotes;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "exported_at")
    private Instant exportedAt;

    @Column(name = "concluded_at")
    private Instant concludedAt;

    @Column(name = "concluded_by_membership_id")
    private UUID concludedByMembershipId;

    @Column(name = "contract_id")
    private UUID contractId;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancelled_by_membership_id")
    private UUID cancelledByMembershipId;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Trava otimista: duas pessoas do RH agindo ao mesmo tempo não sobrescrevem uma à outra. */
    @Version
    private long version;

    protected Admission() {
    }

    public Admission(UUID id, UUID companyId, String inviteeName, String inviteeEmail, MembershipRole role,
                     ContractTerms terms, UUID departmentId, UUID managerMembershipId, LocalDate startDate,
                     String firstDayNotes, UUID createdByMembershipId, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.inviteeName = inviteeName;
        this.inviteeEmail = inviteeEmail;
        this.status = AdmissionStatus.AWAITING_ADMITTEE;
        this.role = role;
        this.employmentType = terms.employmentType();
        this.jobTitle = terms.jobTitle();
        this.salaryAmount = terms.salaryAmount();
        this.weeklyHours = terms.weeklyHours();
        this.contractValue = terms.contractValue();
        this.endDate = terms.plannedEndDate();
        this.departmentId = departmentId;
        this.managerMembershipId = managerMembershipId;
        this.startDate = startDate;
        this.firstDayNotes = firstDayNotes;
        this.createdByMembershipId = createdByMembershipId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Termos propostos, no formato do contrato que nasce na conclusão. */
    public ContractTerms terms() {
        return new ContractTerms(employmentType, jobTitle, salaryAmount, weeklyHours, contractValue, endDate);
    }

    void apply(AdmissionAction action, Instant now) {
        this.status = AdmissionStateMachine.next(status, action);
        this.updatedAt = now;
        if (action == AdmissionAction.SUBMIT) {
            this.submittedAt = now;
        } else if (action == AdmissionAction.EXPORT) {
            this.exportedAt = now;
        }
    }

    void linkMembership(UUID membershipId, Instant now) {
        this.membershipId = membershipId;
        this.updatedAt = now;
    }

    void conclude(UUID byMembershipId, UUID contractId, Instant now) {
        this.concludedByMembershipId = byMembershipId;
        this.contractId = contractId;
        this.concludedAt = now;
        apply(AdmissionAction.CONCLUDE, now);
    }

    void cancel(UUID byMembershipId, String reason, Instant now) {
        this.cancelledByMembershipId = byMembershipId;
        this.cancelReason = reason;
        this.cancelledAt = now;
        apply(AdmissionAction.CANCEL, now);
    }

    void touch(Instant now) {
        this.updatedAt = now;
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

    public String getInviteeName() {
        return inviteeName;
    }

    public String getInviteeEmail() {
        return inviteeEmail;
    }

    public AdmissionStatus getStatus() {
        return status;
    }

    public MembershipRole getRole() {
        return role;
    }

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public UUID getJobPositionId() {
        return jobPositionId;
    }

    public JobLevel getJobLevel() {
        return jobLevel;
    }

    public UUID getGroupId() {
        return groupId;
    }

    void joinGroup(UUID groupId) {
        this.groupId = groupId;
    }

    /** Cargo do catálogo e nível (DEC-RH-100); o nome do cargo vira o job_title dos documentos. */
    void assignPosition(UUID positionId, String positionName, JobLevel level) {
        this.jobPositionId = positionId;
        if (positionName != null) {
            this.jobTitle = positionName;
        }
        this.jobLevel = level;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public UUID getManagerMembershipId() {
        return managerMembershipId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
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

    public String getFirstDayNotes() {
        return firstDayNotes;
    }

    public UUID getCreatedByMembershipId() {
        return createdByMembershipId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getExportedAt() {
        return exportedAt;
    }

    public Instant getConcludedAt() {
        return concludedAt;
    }

    public UUID getContractId() {
        return contractId;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
