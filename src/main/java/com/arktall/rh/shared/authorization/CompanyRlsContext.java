package com.arktall.rh.shared.authorization;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Aplica, na transação corrente, a empresa que as policies de RLS vão enxergar
 * ({@code set_config('app.current_company_id', ..., true)}, equivalente a SET LOCAL — vale só até o fim da
 * transação). Usado pelo {@link CompanyRlsFilter} nas rotas {@code /api/companies/{companyId}/...} e por
 * operações que gravam numa tabela com RLS fora dessas rotas (ex.: o histórico de status gravado na criação da
 * empresa, em {@code POST /api/companies}). Precisa ser chamado dentro de uma transação.
 */
@Component
public class CompanyRlsContext {

    private final EntityManager entityManager;

    public CompanyRlsContext(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void apply(UUID companyId) {
        apply(companyId.toString());
    }

    void apply(String companyId) {
        entityManager.createNativeQuery("select set_config('app.current_company_id', :companyId, true)")
                .setParameter("companyId", companyId)
                .getSingleResult();
    }
}
