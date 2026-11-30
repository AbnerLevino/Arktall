package com.arktall.shared.authorization;

import com.arktall.membership.membership.Membership;

import java.util.UUID;

/**
 * Pessoa com vínculo **aberto** na empresa da URL, seja colaborador ou candidato (DEC-RH-69 item 1). Diferente do
 * {@link CompanyContext}, que exige colaborador: serve às rotas que o admitido (CANDIDATE, sem papel) também usa —
 * "minha admissão", download dos próprios arquivos. A posse do recurso é conferida no serviço; este contexto só
 * garante "tem vínculo aberto aqui e a empresa está ativa".
 */
public record MemberContext(UUID personId, UUID companyId, Membership membership) {

    public boolean isEmployee() {
        return membership.isEmployee();
    }
}
