package com.arktall.membership.membership;

/**
 * Eventos de domínio do vínculo e do contrato (decisão 26 do CLAUDE.md, DEC-RH-56/68), gravados na outbox na mesma
 * transação da operação. Payload só com ids, datas e códigos.
 */
public final class MembershipEvents {

    public static final String AGGREGATE = "membership";

    /** Contratação (direta ou fim da admissão). Payload traz {@code accessDueDate} = início − 1 dia (Acessos). */
    public static final String PERSON_HIRED = "PersonHired";
    public static final String PERSON_TRANSFERRED = "PersonTransferred";
    public static final String ROLE_CHANGED = "RoleChanged";
    public static final String CONTRACT_CHANGED = "ContractChanged";
    public static final String PERSON_TERMINATED = "PersonTerminated";
    /** Vínculo de candidato encerrado sem contratação (ex.: admissão cancelada). */
    public static final String CANDIDACY_CLOSED = "CandidacyClosed";

    private MembershipEvents() {
    }
}
