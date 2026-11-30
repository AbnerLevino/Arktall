package com.arktall.shared.tenancy;

import com.arktall.company.company.CompanyRepository;
import com.arktall.shared.authorization.CompanyRlsContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Executa trabalho fora de uma requisição (rotinas agendadas, worker da outbox) empresa por empresa, cada uma com o
 * seu RLS ligado (DEC-RH-68). Assim uma rotina roda com o mesmo isolamento de uma requisição: um bug nela não lê
 * dados de outra empresa, e a falha numa empresa não derruba as outras. A tabela {@code company} não tem RLS, por
 * isso dá para listar as empresas sem nenhuma porta lateral.
 */
@Component
public class CompanyScopedRunner {

    private static final Logger log = LoggerFactory.getLogger(CompanyScopedRunner.class);

    private final CompanyRepository companyRepository;
    private final CompanyRlsContext companyRlsContext;
    private final TransactionTemplate requiresNew;

    public CompanyScopedRunner(CompanyRepository companyRepository, CompanyRlsContext companyRlsContext,
                               PlatformTransactionManager transactionManager) {
        this.companyRepository = companyRepository;
        this.companyRlsContext = companyRlsContext;
        this.requiresNew = new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Chama {@code work} uma vez por empresa (sem transação aberta); erro numa empresa é registrado e segue. */
    public void forEachCompany(Consumer<UUID> work) {
        for (UUID companyId : companyRepository.findAllIds()) {
            try {
                work.accept(companyId);
            } catch (RuntimeException ex) {
                log.error("Rotina falhou na empresa {}: {}", companyId, ex.getClass().getSimpleName(), ex);
            }
        }
    }

    /** Roda {@code work} numa transação nova com o RLS de {@code companyId} ligado. */
    public <T> T inCompany(UUID companyId, Supplier<T> work) {
        return requiresNew.execute(status -> {
            companyRlsContext.apply(companyId);
            return work.get();
        });
    }

    public void inCompany(UUID companyId, Runnable work) {
        inCompany(companyId, () -> {
            work.run();
            return null;
        });
    }
}
