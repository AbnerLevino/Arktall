package com.arktall.admission.admission;

import com.arktall.membership.record.CpfValidator;
import com.arktall.membership.record.EmployeeBankAccount;
import com.arktall.membership.record.EmployeeDependent;
import com.arktall.membership.record.EmployeeRecord;
import com.arktall.membership.record.EmployeeRecordService;
import com.arktall.membership.record.EmployeeSensitiveData;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Ficha para a tela. {@code masked}: CPF {@code ***.456.789-**}, conta e Pix com só o final visível, sensíveis
 * ausentes. {@code full}: tudo (o próprio admitido, ou o RH em leitura auditada).
 */
public record RecordView(boolean masked, Personal personal, Bank bankAccount, List<Dependent> dependents,
                         Boolean noDependents, Boolean transportVoucherOptIn, Sensitive sensitive) {

    public record Personal(String fullName, String socialName, LocalDate birthDate, String cpf, String nationality,
                           String birthplace, String maritalStatus, String educationLevel, String motherName,
                           String pisNis, String postalCode, String street, String number, String complement,
                           String district, String city, String state, String phone, String personalEmail,
                           String emergencyContactName, String emergencyContactPhone) {
    }

    public record Bank(String bankCode, String branch, String accountNumber, String accountType, String pixKey) {
    }

    public record Dependent(String fullName, LocalDate birthDate, String cpf, String relationship,
                            boolean forIncomeTax, boolean forFamilyAllowance) {
    }

    public record Sensitive(String raceColor, Boolean hasDisability, String disabilityType) {
    }

    static RecordView empty() {
        return new RecordView(true, null, null, List.of(), null, null, null);
    }

    static RecordView masked(EmployeeRecordService.Snapshot s) {
        return build(s, Optional.empty(), true);
    }

    static RecordView full(EmployeeRecordService.Snapshot s, Optional<EmployeeSensitiveData> sensitive) {
        return build(s, sensitive, false);
    }

    private static RecordView build(EmployeeRecordService.Snapshot s, Optional<EmployeeSensitiveData> sensitive,
                                    boolean mask) {
        EmployeeRecord r = s.record();
        Personal personal = r == null ? null : new Personal(r.getFullName(), r.getSocialName(), r.getBirthDate(),
                mask ? CpfValidator.mask(r.getCpf()) : r.getCpf(), r.getNationality(), r.getBirthplace(),
                r.getMaritalStatus(), r.getEducationLevel(), r.getMotherName(),
                mask ? tail(r.getPisNis()) : r.getPisNis(), r.getPostalCode(), r.getStreet(), r.getNumber(),
                r.getComplement(), r.getDistrict(), r.getCity(), r.getState(), r.getPhone(), r.getPersonalEmail(),
                r.getEmergencyContactName(), r.getEmergencyContactPhone());
        EmployeeBankAccount b = s.bankAccount();
        Bank bank = b == null ? null : new Bank(b.getBankCode(), b.getBranch(),
                mask ? tail(b.getAccountNumber()) : b.getAccountNumber(), b.getAccountType(),
                mask ? tail(b.getPixKey()) : b.getPixKey());
        List<Dependent> dependents = s.dependents().stream().map(d -> new Dependent(d.getFullName(),
                d.getBirthDate(), mask ? CpfValidator.mask(d.getCpf()) : d.getCpf(), d.getRelationship(),
                d.isForIncomeTax(), d.isForFamilyAllowance())).toList();
        Sensitive sens = mask ? null : sensitive.map(x -> new Sensitive(x.getRaceColor(), x.getHasDisability(),
                x.getDisabilityType())).orElse(null);
        return new RecordView(mask, personal, bank, dependents, r == null ? null : r.getNoDependents(),
                r == null ? null : r.getTransportVoucherOptIn(), sens);
    }

    private static String tail(String value) {
        if (value == null || value.length() <= 4) {
            return value == null ? null : "••••";
        }
        return "••••" + value.substring(value.length() - 4);
    }
}
