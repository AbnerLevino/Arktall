package com.arktall.membership.contract;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Termos de um contrato: o que a admissão propõe e o que vira {@link EmploymentContract} na contratação.
 * {@code salaryAmount} para os tipos com remuneração; {@code contractValue} só no PJ.
 */
public record ContractTerms(EmploymentType employmentType, String jobTitle, BigDecimal salaryAmount,
                            BigDecimal weeklyHours, BigDecimal contractValue, LocalDate plannedEndDate) {

    public static ContractTerms clt(String jobTitle, BigDecimal salaryAmount, BigDecimal weeklyHours) {
        return new ContractTerms(EmploymentType.CLT, jobTitle, salaryAmount, weeklyHours, null, null);
    }

    public ContractTerms withJobTitle(String newJobTitle) {
        return new ContractTerms(employmentType, newJobTitle, salaryAmount, weeklyHours, contractValue,
                plannedEndDate);
    }
}
