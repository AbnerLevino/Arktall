package com.arktall.membership.contract;

import com.arktall.membership.EndReason;
import com.arktall.membership.contract.exception.InvalidContractException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Matriz motivo × tipo (provisória, docs/CONTRATOS-E-PROCESSOS-DP.md) e regras dos termos (DEC-RH-53). */
class EmploymentTypeTest {

    @Test
    void matrixFollowsTheProvisionalTable() {
        assertThat(EmploymentType.CLT.allows(EndReason.RETIREMENT)).isTrue();
        assertThat(EmploymentType.CLT.allows(EndReason.CONTRACT_END)).isFalse();
        assertThat(EmploymentType.INTERN.allows(EndReason.DISMISSAL_WITH_CAUSE)).isFalse();
        assertThat(EmploymentType.CONTRACTOR.allows(EndReason.DISMISSAL_WITH_CAUSE)).isFalse();
        assertThat(EmploymentType.CONTRACTOR.allows(EndReason.MUTUAL_AGREEMENT)).isTrue();
        assertThat(EmploymentType.APPRENTICE.allows(EndReason.MUTUAL_AGREEMENT)).isFalse();
        assertThat(EmploymentType.TEMPORARY.allows(EndReason.MUTUAL_AGREEMENT)).isFalse();
        assertThat(EmploymentType.CLT_TRIAL.allows(EndReason.CONTRACT_END)).isTrue();
        for (EmploymentType type : EmploymentType.values()) {
            assertThat(type.allows(EndReason.RESIGNATION)).isTrue();
            assertThat(type.allows(EndReason.DISMISSAL_WITHOUT_CAUSE)).isTrue();
            assertThat(type.allows(EndReason.CONTRACT_CHANGE)).isTrue();
        }
    }

    @Test
    void typesWithLegalTermRequirePlannedEndDate() {
        assertThat(EmploymentType.CLT.requiresPlannedEndDate()).isFalse();
        assertThat(EmploymentType.CONTRACTOR.requiresPlannedEndDate()).isFalse();
        assertThat(EmploymentType.INTERN.requiresPlannedEndDate()).isTrue();
        assertThatThrownBy(() -> ContractService.validate(new ContractTerms(EmploymentType.INTERN, "Estágio",
                new BigDecimal("1500"), new BigDecimal("30"), null, null), LocalDate.now()))
                .isInstanceOf(InvalidContractException.class);
    }

    @Test
    void contractorHasContractValueNeverSalary() {
        assertThatThrownBy(() -> ContractService.validate(new ContractTerms(EmploymentType.CONTRACTOR, "Dev",
                new BigDecimal("9000"), null, null, null), LocalDate.now()))
                .isInstanceOf(InvalidContractException.class);
        assertThatThrownBy(() -> ContractService.validate(new ContractTerms(EmploymentType.CLT, "Dev",
                null, null, new BigDecimal("9000"), null), LocalDate.now()))
                .isInstanceOf(InvalidContractException.class);
        ContractService.validate(new ContractTerms(EmploymentType.CONTRACTOR, "Dev", null, null,
                new BigDecimal("9000"), null), LocalDate.now());
    }
}
