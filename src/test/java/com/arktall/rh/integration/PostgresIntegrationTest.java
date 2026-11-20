package com.arktall.rh.integration;

import com.arktall.rh.company.company.Company;
import com.arktall.rh.company.company.CompanyRepository;
import com.arktall.rh.company.department.Department;
import com.arktall.rh.company.department.DepartmentManager;
import com.arktall.rh.company.department.DepartmentManagerRepository;
import com.arktall.rh.company.department.DepartmentRepository;
import com.arktall.rh.identity.person.Person;
import com.arktall.rh.identity.person.PersonRepository;
import com.arktall.rh.membership.membership.Membership;
import com.arktall.rh.membership.membership.MembershipRepository;
import com.arktall.rh.membership.membership.MembershipRole;
import com.arktall.rh.membership.membership.MembershipType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes de integração contra um Postgres 16 real (Testcontainers): tudo aqui é regra que só o banco garante
 * (índice único, FK composta, RLS) e que nenhum teste com mock consegue verificar. O {@code ddl-auto: validate}
 * do {@code application.yml} principal também garante, só de o contexto subir, que as entidades JPA (bloco 2)
 * batem exatamente com o schema das migrations V1-V8.
 */
@SpringBootTest
@Testcontainers
class PostgresIntegrationTest {

    /**
     * O usuário padrão do container (definido via POSTGRES_USER) nasce superusuário — e superusuário sempre
     * ignora RLS, com ou sem FORCE. Isso não reflete produção (lá o app conecta com um usuário comum, dono do
     * schema mas não superusuário), então criamos um segundo papel sem esse privilégio e fazemos a aplicação
     * conectar como ele — só assim o teste de RLS abaixo testa algo real.
     */
    private static final String APP_USERNAME = "arktall_app";
    private static final String APP_PASSWORD = "arktall_app";

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        try (Connection superuserConnection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement statement = superuserConnection.createStatement()) {
            statement.execute("create role " + APP_USERNAME + " login password '" + APP_PASSWORD
                    + "' nosuperuser nobypassrls");
            statement.execute("grant all privileges on schema public to " + APP_USERNAME);
            statement.execute(
                    "grant all privileges on database " + postgres.getDatabaseName() + " to " + APP_USERNAME);
        }
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", () -> APP_USERNAME);
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
    }

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private DepartmentManagerRepository departmentManagerRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void contextLoadsAndMigrationsApplyCleanly() {
        // ddl-auto: validate já teria falhado o contexto inteiro se as entidades não batessem com o schema
        // real criado pelas migrations V1-V8 — chegar aqui já é a verificação.
        assertThat(companyRepository).isNotNull();
    }

    @Test
    @Transactional
    void rejectsSecondOpenMembershipForSamePersonAndCompany() {
        Company company = companyRepository.saveAndFlush(newCompany("00.000.001/0001-00"));
        Person person = personRepository.saveAndFlush(newPerson());
        setCompanyContext(company.getId());

        membershipRepository.saveAndFlush(openMembership(person.getId(), company.getId()));

        assertThatThrownBy(() -> membershipRepository.saveAndFlush(openMembership(person.getId(), company.getId())))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_membership_open");
    }

    @Test
    @Transactional
    void rejectsSecondActiveManagerForSamePair() {
        DepartmentManagerFixture fixture = departmentManagerFixture("00.000.002/0001-00");

        assertThatThrownBy(() -> departmentManagerRepository.saveAndFlush(
                new DepartmentManager(UUID.randomUUID(), fixture.department.getId(), fixture.membership.getId(),
                        fixture.company.getId(), Instant.now())))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_department_manager_active");
        // a partir daqui a transação do Postgres está abortada (comportamento normal após uma violação de
        // constraint) — por isso o cenário de reatribuição depois de encerrar vive num teste próprio, com
        // sua própria transação.
    }

    @Test
    @Transactional
    void allowsReassigningManagerAfterClosingThePreviousOne() {
        DepartmentManagerFixture fixture = departmentManagerFixture("00.000.007/0001-00");

        // exatamente o cenário que motivou trocar a PK composta original de department_manager por um id
        // próprio (V8): a mesma dupla departamento+gerente pode voltar a ser atribuída depois de encerrada.
        fixture.departmentManager.close(Instant.now());
        departmentManagerRepository.saveAndFlush(fixture.departmentManager);
        DepartmentManager second = departmentManagerRepository.saveAndFlush(
                new DepartmentManager(UUID.randomUUID(), fixture.department.getId(), fixture.membership.getId(),
                        fixture.company.getId(), Instant.now()));

        assertThat(second.isActive()).isTrue();
    }

    @Test
    @Transactional
    void rejectsCrossCompanyParentDepartment() {
        Company companyA = companyRepository.saveAndFlush(newCompany("00.000.003/0001-00"));
        Company companyB = companyRepository.saveAndFlush(newCompany("00.000.004/0001-00"));
        setCompanyContext(companyB.getId());
        Department departmentFromB = departmentRepository.saveAndFlush(
                new Department(UUID.randomUUID(), companyB.getId(), "Dept B", null));

        setCompanyContext(companyA.getId());
        assertThatThrownBy(() -> departmentRepository.saveAndFlush(
                new Department(UUID.randomUUID(), companyA.getId(), "Dept A filho inválido",
                        departmentFromB.getId())))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("department_parent_department_id_company_id_fkey");
    }

    @Test
    void rlsFailsClosedWithoutContextAndFiltersWhenContextIsSet() {
        UUID companyAId = UUID.randomUUID();
        UUID companyBId = UUID.randomUUID();
        UUID departmentAId = UUID.randomUUID();
        UUID departmentBId = UUID.randomUUID();
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {
            companyRepository.save(new Company(companyAId, "Empresa A", null, "00.000.005/0001-00", Instant.now()));
            companyRepository.save(new Company(companyBId, "Empresa B", null, "00.000.006/0001-00", Instant.now()));
            setCompanyContext(companyAId);
            departmentRepository.save(new Department(departmentAId, companyAId, "Dept A", null));
        });
        transactionTemplate.executeWithoutResult(status -> {
            setCompanyContext(companyBId);
            departmentRepository.save(new Department(departmentBId, companyBId, "Dept B", null));
        });

        // nova transação, sem ninguém ter setado app.current_company_id: a policy nunca casa e a tabela
        // aparece vazia (falha fechado) — é o mesmo "sem contexto" que aconteceria se o CompanyRlsFilter
        // nunca tivesse rodado para essa requisição.
        List<Department> withoutContext = transactionTemplate.execute(status -> departmentRepository.findAll());
        assertThat(withoutContext).isEmpty();

        List<Department> withContextA = transactionTemplate.execute(status -> {
            setCompanyContext(companyAId);
            return departmentRepository.findAll();
        });
        assertThat(withContextA).extracting(Department::getId).containsExactly(departmentAId);
    }

    private DepartmentManagerFixture departmentManagerFixture(String taxId) {
        Company company = companyRepository.saveAndFlush(newCompany(taxId));
        Person person = personRepository.saveAndFlush(newPerson());
        setCompanyContext(company.getId());
        Department department = departmentRepository.saveAndFlush(
                new Department(UUID.randomUUID(), company.getId(), "Engenharia", null));
        Membership membership = membershipRepository.saveAndFlush(
                new Membership(UUID.randomUUID(), person.getId(), company.getId(), MembershipType.EMPLOYEE,
                        MembershipRole.MANAGER, department.getId(), "Head", LocalDate.now(), Instant.now()));
        DepartmentManager departmentManager = departmentManagerRepository.saveAndFlush(
                new DepartmentManager(UUID.randomUUID(), department.getId(), membership.getId(), company.getId(),
                        Instant.now()));
        return new DepartmentManagerFixture(company, department, membership, departmentManager);
    }

    private record DepartmentManagerFixture(Company company, Department department, Membership membership,
                                              DepartmentManager departmentManager) {
    }

    private void setCompanyContext(UUID companyId) {
        entityManager.createNativeQuery("select set_config('app.current_company_id', :companyId, true)")
                .setParameter("companyId", companyId.toString())
                .getSingleResult();
    }

    private Company newCompany(String taxId) {
        return new Company(UUID.randomUUID(), "Empresa de teste", null, taxId, Instant.now());
    }

    private Person newPerson() {
        return new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com", "hash", Instant.now());
    }

    private Membership openMembership(UUID personId, UUID companyId) {
        return new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE,
                MembershipRole.MEMBER, null, null, LocalDate.now(), Instant.now());
    }
}
