package com.arktall.admission;

import com.arktall.membership.contract.EmploymentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Regra da plataforma: o que um tipo de contrato exige numa etapa (V23). Só leitura. */
@Entity
@Table(name = "contract_step_rule")
public class ContractStepRule {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "step_code", nullable = false, length = 20)
    private Journey.StepCode stepCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StepMode mode;

    @Column(name = "default_on", nullable = false)
    private boolean defaultOn;

    @Column(name = "esocial_event", length = 10)
    private String esocialEvent;

    @Column(name = "due_days_before_start")
    private Integer dueDaysBeforeStart;

    @Column(name = "legal_basis", length = 300)
    private String legalBasis;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(nullable = false, length = 20)
    private String status;

    protected ContractStepRule() {
    }

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public Journey.StepCode getStepCode() {
        return stepCode;
    }

    public StepMode getMode() {
        return mode;
    }

    public boolean isDefaultOn() {
        return defaultOn;
    }

    public String getEsocialEvent() {
        return esocialEvent;
    }

    public Integer getDueDaysBeforeStart() {
        return dueDaysBeforeStart;
    }

    public String getLegalBasis() {
        return legalBasis;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public String getStatus() {
        return status;
    }
}
