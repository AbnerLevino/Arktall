package com.arktall.rh.shared.authorization;

import jakarta.persistence.EntityManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Segunda camada de isolamento entre empresas (RLS do Postgres, atrás do filtro explícito por company_id que
 * cada repositório já faz): para qualquer rota {@code /api/companies/{companyId}/...}, abre uma transação
 * envolvendo a requisição inteira e aplica {@code set_config('app.current_company_id', ..., true)} (equivalente
 * a SET LOCAL) antes de deixar o controller/serviço rodar, para que as policies de RLS das migrations V5-V8
 * consigam filtrar. Sem isso, a policy nunca casa e as tabelas aparecem vazias (RLS falha fechado).
 *
 * Isso reintroduz, só para essas rotas, uma transação que dura a requisição inteira — uma excessão deliberada ao
 * open-in-view desligado no projeto, necessária para o SET LOCAL valer para as mesmas queries que o controller
 * vai disparar depois. Ainda não testado contra um Postgres real (ver pendência de ambiente da Etapa 0).
 */
@Component
public class CompanyRlsFilter extends OncePerRequestFilter {

    private static final Pattern COMPANY_PATH = Pattern.compile("^/api/companies/([0-9a-fA-F-]{36})(?:/.*)?$");

    private final PlatformTransactionManager transactionManager;
    private final EntityManager entityManager;

    public CompanyRlsFilter(PlatformTransactionManager transactionManager, EntityManager entityManager) {
        this.transactionManager = transactionManager;
        this.entityManager = entityManager;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Matcher matcher = COMPANY_PATH.matcher(request.getRequestURI());
        if (!matcher.matches()) {
            chain.doFilter(request, response);
            return;
        }

        String companyId = matcher.group(1);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                entityManager.createNativeQuery("select set_config('app.current_company_id', :companyId, true)")
                        .setParameter("companyId", companyId)
                        .getSingleResult();
                try {
                    chain.doFilter(request, response);
                } catch (IOException | ServletException ex) {
                    throw new FilterChainExecutionException(ex);
                }
            });
        } catch (FilterChainExecutionException ex) {
            ex.rethrow();
        }
    }

    private static final class FilterChainExecutionException extends RuntimeException {

        FilterChainExecutionException(Exception cause) {
            super(cause);
        }

        void rethrow() throws IOException, ServletException {
            Throwable cause = getCause();
            if (cause instanceof IOException ioException) {
                throw ioException;
            }
            if (cause instanceof ServletException servletException) {
                throw servletException;
            }
            throw this;
        }
    }
}
