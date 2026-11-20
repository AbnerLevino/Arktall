package com.arktall.rh.shared.authorization;

import com.arktall.rh.membership.membership.Membership;

import java.util.UUID;

/**
 * Resolvido pelo {@link CompanyContextArgumentResolver} a partir do token de acesso e do {@code companyId} na
 * URL: carrega quem está autenticado, em qual empresa, e o vínculo já confirmado como funcionário ativo com o
 * papel exigido.
 */
public record CompanyContext(UUID personId, UUID companyId, Membership membership) {
}
