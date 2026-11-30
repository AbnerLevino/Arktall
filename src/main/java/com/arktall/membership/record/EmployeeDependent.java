package com.arktall.membership.record;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Dependente (V20). Dados de criança: o mínimo necessário. */
@Entity
@Table(name = "employee_dependent")
public class EmployeeDependent {

    @Id
    UUID id;
    @Column(name = "company_id", nullable = false)
    UUID companyId;
    @Column(name = "membership_id", nullable = false)
    UUID membershipId;
    @Column(name = "full_name", nullable = false)
    String fullName;
    @Column(name = "birth_date", nullable = false)
    LocalDate birthDate;
    String cpf;
    @Column(nullable = false)
    String relationship;
    @Column(name = "for_income_tax", nullable = false)
    boolean forIncomeTax;
    @Column(name = "for_family_allowance", nullable = false)
    boolean forFamilyAllowance;
    @Column(name = "valid_from", nullable = false)
    LocalDate validFrom;
    @Column(name = "valid_to")
    LocalDate validTo;

    protected EmployeeDependent() {
    }

    EmployeeDependent(UUID companyId, UUID membershipId, LocalDate validFrom) {
        this.id = UUID.randomUUID();
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.validFrom = validFrom;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getCpf() {
        return cpf;
    }

    public String getRelationship() {
        return relationship;
    }

    public boolean isForIncomeTax() {
        return forIncomeTax;
    }

    public boolean isForFamilyAllowance() {
        return forFamilyAllowance;
    }
}
