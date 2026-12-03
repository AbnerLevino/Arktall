package com.arktall.support;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Base dos testes de integração novos: um único Postgres 16 real para todas as classes que herdam daqui
 * (container iniciado uma vez por JVM) e um único contexto Spring em cache. A aplicação conecta como
 * {@code arktall_app}, sem superusuário e sem BYPASSRLS — igual a produção —, para o RLS com FORCE ser testado de
 * verdade (mesmo raciocínio do {@code PostgresIntegrationTest}).
 */
@SpringBootTest(properties = "arktall.jobs.enabled=false")
@AutoConfigureMockMvc
public abstract class PostgresTestBase {

    private static final String APP_USERNAME = "arktall_app";
    private static final String APP_PASSWORD = "arktall_app";

    @SuppressWarnings("resource")
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement statement = connection.createStatement()) {
            statement.execute("create role " + APP_USERNAME + " login password '" + APP_PASSWORD
                    + "' nosuperuser nobypassrls");
            statement.execute("grant all privileges on schema public to " + APP_USERNAME);
            statement.execute("grant all privileges on database " + POSTGRES.getDatabaseName() + " to "
                    + APP_USERNAME);
        } catch (Exception ex) {
            throw new IllegalStateException("Não foi possível preparar o Postgres de teste", ex);
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> APP_USERNAME);
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
        registry.add("arktall.files.root", () -> System.getProperty("java.io.tmpdir") + "/arktall-test-files");
    }

    @Autowired
    protected PlatformTransactionManager transactionManager;

    @PersistenceContext
    protected EntityManager entityManager;

    /** Roda {@code work} numa transação própria com o RLS da empresa ligado. */
    protected <T> T inCompany(UUID companyId, Supplier<T> work) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            entityManager.createNativeQuery("select set_config('app.current_company_id', :id, true)")
                    .setParameter("id", companyId.toString())
                    .getSingleResult();
            return work.get();
        });
    }

    protected void inCompany(UUID companyId, Runnable work) {
        inCompany(companyId, () -> {
            work.run();
            return null;
        });
    }

    protected <T> T inTransaction(Supplier<T> work) {
        return new TransactionTemplate(transactionManager).execute(status -> work.get());
    }
}
