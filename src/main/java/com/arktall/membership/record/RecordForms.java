package com.arktall.membership.record;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Formulários da ficha, um por {@code FormCode} do catálogo (A5). Bean Validation para formato; as regras que
 * cruzam campos (CPF com dígito, deficiência com tipo, IR exige CPF) ficam no {@link EmployeeRecordService}.
 */
public final class RecordForms {

    private RecordForms() {
    }

    public record PersonalData(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 150) String socialName,
            @NotNull @Past LocalDate birthDate,
            @NotBlank String cpf,
            @Size(max = 60) String nationality,
            @Size(max = 100) String birthplace,
            @Pattern(regexp = "SINGLE|MARRIED|STABLE_UNION|DIVORCED|SEPARATED|WIDOWED") String maritalStatus,
            @Pattern(regexp = "ELEMENTARY_INCOMPLETE|ELEMENTARY|HIGH_SCHOOL_INCOMPLETE|HIGH_SCHOOL|HIGHER_INCOMPLETE"
                    + "|HIGHER|POSTGRADUATE|MASTER|DOCTORATE") String educationLevel,
            @Size(max = 150) String motherName,
            @Pattern(regexp = "\\d{11}") String pisNis,
            @NotBlank @Pattern(regexp = "\\d{5}-?\\d{3}") String postalCode,
            @NotBlank @Size(max = 150) String street,
            @NotBlank @Size(max = 20) String number,
            @Size(max = 100) String complement,
            @NotBlank @Size(max = 100) String district,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String state,
            @NotBlank @Size(max = 20) String phone,
            @Email @Size(max = 254) String personalEmail,
            @Size(max = 150) String emergencyContactName,
            @Size(max = 20) String emergencyContactPhone) {
    }

    public record SensitiveData(
            @NotNull @Pattern(regexp = "WHITE|BLACK|BROWN|YELLOW|INDIGENOUS|NOT_INFORMED") String raceColor,
            @NotNull Boolean hasDisability,
            @Pattern(regexp = "PHYSICAL|HEARING|VISUAL|INTELLECTUAL|MENTAL|REHABILITATED") String disabilityType) {
    }

    public record BankAccount(
            @NotBlank @Pattern(regexp = "\\d{3}") String bankCode,
            @NotBlank @Size(max = 10) String branch,
            @NotBlank @Size(max = 20) String accountNumber,
            @NotNull @Pattern(regexp = "CHECKING|SAVINGS|SALARY|PAYMENT") String accountType,
            @Size(max = 100) String pixKey) {
    }

    public record Dependent(
            @NotBlank @Size(max = 150) String fullName,
            @NotNull @Past LocalDate birthDate,
            String cpf,
            @NotNull @Pattern(regexp = "CHILD|STEPCHILD|SPOUSE|PARTNER|PARENT|OTHER") String relationship,
            boolean forIncomeTax,
            boolean forFamilyAllowance) {
    }

    public record Dependents(boolean noDependents, @NotNull @Size(max = 20) List<@Valid Dependent> dependents) {
    }

    public record Benefits(@NotNull Boolean transportVoucherOptIn) {
    }
}
