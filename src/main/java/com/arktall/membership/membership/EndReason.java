package com.arktall.membership.membership;

public enum EndReason {
    RESIGNATION,
    DISMISSAL_WITH_CAUSE,
    DISMISSAL_WITHOUT_CAUSE,
    RETIREMENT,
    CONTRACT_END,
    MUTUAL_AGREEMENT,
    /** Fecha a vigência sem desligar a pessoa: experiência → indeterminado, estágio → CLT etc. (DEC-RH-53). */
    CONTRACT_CHANGE
}
