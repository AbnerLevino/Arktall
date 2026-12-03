package com.arktall.membership.record;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Conta para pagamento, com vigência (V20). */
@Entity
@Table(name = "employee_bank_account")
public class EmployeeBankAccount {

    @Id
    UUID id;
    @Column(name = "company_id", nullable = false)
    UUID companyId;
    @Column(name = "membership_id", nullable = false)
    UUID membershipId;
    @Column(name = "bank_code", nullable = false)
    String bankCode;
    @Column(nullable = false)
    String branch;
    @Column(name = "account_number", nullable = false)
    String accountNumber;
    @Column(name = "account_type", nullable = false)
    String accountType;
    @Column(name = "pix_key")
    String pixKey;
    @Column(name = "valid_from", nullable = false)
    LocalDate validFrom;
    @Column(name = "valid_to")
    LocalDate validTo;

    protected EmployeeBankAccount() {
    }

    EmployeeBankAccount(UUID companyId, UUID membershipId, LocalDate validFrom) {
        this.id = UUID.randomUUID();
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.validFrom = validFrom;
    }

    public String getBankCode() {
        return bankCode;
    }

    public String getBranch() {
        return branch;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getPixKey() {
        return pixKey;
    }
}
