package com.arktall.admission;

import com.arktall.membership.contract.EmploymentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Política da empresa para um tipo de contrato (V23): ligado ou não, etapas opcionais, padrão de experiência. */
@Entity
@Table(name = "company_contract_setting")
@IdClass(CompanyContractSetting.Key.class)
public class CompanyContractSetting {

    public record Key(UUID companyId, EmploymentType employmentType) implements Serializable {
        public Key() {
            this(null, null);
        }
    }

    @Id
    @Column(name = "company_id")
    private UUID companyId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", length = 20)
    private EmploymentType employmentType;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "medical_exam")
    private Boolean medicalExam;

    private Boolean signatures;

    @Column(name = "trial_first_days")
    private Integer trialFirstDays;

    @Column(name = "trial_second_days")
    private Integer trialSecondDays;

    @Column(name = "updated_by_membership_id", nullable = false)
    private UUID updatedByMembershipId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CompanyContractSetting() {
    }

    CompanyContractSetting(UUID companyId, EmploymentType employmentType) {
        this.companyId = companyId;
        this.employmentType = employmentType;
        this.enabled = true;
    }

    void update(boolean enabled, Boolean medicalExam, Boolean signatures, Integer trialFirstDays,
                Integer trialSecondDays, UUID updatedBy, Instant now) {
        this.enabled = enabled;
        this.medicalExam = medicalExam;
        this.signatures = signatures;
        this.trialFirstDays = trialFirstDays;
        this.trialSecondDays = trialSecondDays;
        this.updatedByMembershipId = updatedBy;
        this.updatedAt = now;
    }

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Boolean getMedicalExam() {
        return medicalExam;
    }

    public Boolean getSignatures() {
        return signatures;
    }

    public Integer getTrialFirstDays() {
        return trialFirstDays;
    }

    public Integer getTrialSecondDays() {
        return trialSecondDays;
    }
}
