package com.arktall.membership.contract;

import com.arktall.membership.membership.EndReason;

import java.util.EnumSet;
import java.util.Set;

/**
 * Tipo de contrato (DEC-RH-53, docs/CONTRATOS-E-PROCESSOS-DP.md). Espelha, para dar erro claro antes do banco, os
 * mesmos CHECKs da V10: quais tipos exigem prazo e a matriz motivo × tipo — PROVISÓRIA até a validação com
 * contadores (P-6). Mudou aqui, muda na migration.
 */
public enum EmploymentType {
    CLT,
    CLT_TRIAL,
    CLT_FIXED_TERM,
    APPRENTICE,
    INTERN,
    TEMPORARY,
    CONTRACTOR;

    /** Tipos em que a lei fixa um prazo: a data de fim combinada é obrigatória. */
    public boolean requiresPlannedEndDate() {
        return this != CLT && this != CONTRACTOR;
    }

    /** Empregado de fato (CLT e aprendiz): só eles são "funcionário" nas telas (DEC-RH-52). */
    public boolean isEmployment() {
        return this == CLT || this == CLT_TRIAL || this == CLT_FIXED_TERM || this == APPRENTICE;
    }

    public boolean allows(EndReason reason) {
        return allowedEndReasons().contains(reason);
    }

    public Set<EndReason> allowedEndReasons() {
        Set<EndReason> allowed = EnumSet.of(EndReason.RESIGNATION, EndReason.DISMISSAL_WITHOUT_CAUSE,
                EndReason.CONTRACT_CHANGE);
        if (this != INTERN && this != CONTRACTOR) {
            allowed.add(EndReason.DISMISSAL_WITH_CAUSE);
        }
        if (this != APPRENTICE && this != TEMPORARY) {
            allowed.add(EndReason.MUTUAL_AGREEMENT);
        }
        if (this != CLT) {
            allowed.add(EndReason.CONTRACT_END);
        }
        if (this == CLT) {
            allowed.add(EndReason.RETIREMENT);
        }
        return allowed;
    }
}
