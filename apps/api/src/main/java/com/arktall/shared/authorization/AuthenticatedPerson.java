package com.arktall.shared.authorization;

import java.util.UUID;

/**
 * Pessoa autenticada, sem empresa: para rotas fora de {@code /api/companies/{companyId}/...} (ex.: {@code GET
 * /api/me}, aceite de convite). Resolvida do token de acesso por {@link AuthenticatedPersonArgumentResolver}; não
 * diz nada sobre vínculo nem papel.
 */
public record AuthenticatedPerson(UUID personId) {
}
