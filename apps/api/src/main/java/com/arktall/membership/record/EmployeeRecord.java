package com.arktall.membership.record;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Ficha de registro, uma por vínculo (V20). Campos públicos de pacote: só o {@link EmployeeRecordService} muda. */
@Entity
@Table(name = "employee_record")
public class EmployeeRecord {

    @Id
    UUID id;
    @Column(name = "company_id", nullable = false)
    UUID companyId;
    @Column(name = "membership_id", nullable = false)
    UUID membershipId;
    @Column(name = "full_name")
    String fullName;
    @Column(name = "social_name")
    String socialName;
    @Column(name = "birth_date")
    LocalDate birthDate;
    @Column(length = 11)
    String cpf;
    String nationality;
    String birthplace;
    @Column(name = "marital_status")
    String maritalStatus;
    @Column(name = "education_level")
    String educationLevel;
    @Column(name = "mother_name")
    String motherName;
    @Column(name = "pis_nis", length = 11)
    String pisNis;
    @Column(name = "postal_code", length = 8)
    String postalCode;
    String street;
    String number;
    String complement;
    String district;
    String city;
    @Column(length = 2)
    String state;
    String phone;
    @Column(name = "personal_email")
    String personalEmail;
    @Column(name = "emergency_contact_name")
    String emergencyContactName;
    @Column(name = "emergency_contact_phone")
    String emergencyContactPhone;
    @Column(name = "transport_voucher_opt_in")
    Boolean transportVoucherOptIn;
    @Column(name = "no_dependents")
    Boolean noDependents;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields", nullable = false, columnDefinition = "jsonb")
    Map<String, Object> customFields = new HashMap<>();
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    protected EmployeeRecord() {
    }

    EmployeeRecord(UUID companyId, UUID membershipId, Instant now) {
        this.id = UUID.randomUUID();
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSocialName() {
        return socialName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getCpf() {
        return cpf;
    }

    public String getNationality() {
        return nationality;
    }

    public String getBirthplace() {
        return birthplace;
    }

    public String getMaritalStatus() {
        return maritalStatus;
    }

    public String getEducationLevel() {
        return educationLevel;
    }

    public String getMotherName() {
        return motherName;
    }

    public String getPisNis() {
        return pisNis;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getStreet() {
        return street;
    }

    public String getNumber() {
        return number;
    }

    public String getComplement() {
        return complement;
    }

    public String getDistrict() {
        return district;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getPhone() {
        return phone;
    }

    public String getPersonalEmail() {
        return personalEmail;
    }

    public String getEmergencyContactName() {
        return emergencyContactName;
    }

    public String getEmergencyContactPhone() {
        return emergencyContactPhone;
    }

    public Boolean getTransportVoucherOptIn() {
        return transportVoucherOptIn;
    }

    public Boolean getNoDependents() {
        return noDependents;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
