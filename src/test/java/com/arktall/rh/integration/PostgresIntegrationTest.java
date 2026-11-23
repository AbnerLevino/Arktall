package com.arktall.rh.integration;

import com.arktall.rh.company.company.Company;
import com.arktall.rh.company.company.CompanyRepository;
import com.arktall.rh.company.company.CompanyService;
import com.arktall.rh.company.company.CompanyStatus;
import com.arktall.rh.company.company.CompanyStatusChange;
import com.arktall.rh.company.company.CompanyStatusChangeRepository;
import com.arktall.rh.company.department.Department;
import com.arktall.rh.company.department.DepartmentManager;
import com.arktall.rh.company.department.DepartmentManagerRepository;
import com.arktall.rh.company.department.DepartmentRepository;
import com.arktall.rh.identity.person.Person;
import com.arktall.rh.identity.person.PersonDirectory;
import com.arktall.rh.identity.person.PersonRepository;
import com.arktall.rh.identity.person.RegistrationService;
import com.arktall.rh.demo.DemoDataSeeder;
import com.arktall.rh.platform.PlatformAdminService;
import com.arktall.rh.identity.session.AccessTokenService;
import com.arktall.rh.membership.membership.Membership;
import com.arktall.rh.membership.membership.MembershipRepository;
import com.arktall.rh.membership.membership.MembershipRole;
import com.arktall.rh.membership.membership.MembershipType;
import com.arktall.rh.platform.PlatformAdmin;
import com.arktall.rh.platform.PlatformAdminRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração contra um Postgres 16 real (Testcontainers): tudo aqui é regra que só o banco garante
 * (índice único, FK composta, RLS) e que nenhum teste com mock consegue verificar. O {@code ddl-auto: validate}
 * do {@code application.yml} principal também garante, só de o contexto subir, que as entidades JPA (bloco 2)
 * batem exatamente com o schema das migrations.
 */
@SpringBootTest
@AutoConfigureMockMvc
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
    private PlatformAdminRepository platformAdminRepository;

    @Autowired
    private CompanyStatusChangeRepository companyStatusChangeRepository;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenService accessTokenService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private PersonDirectory personDirectory;

    @Autowired
    private PlatformAdminService platformAdminService;

    @Test
    void demoSeederCreatesPlatformAdminAndCompanyOnlyOnce() {
        // O perfil demo não está ativo nos testes; o seeder é montado à mão com os beans reais.
        String email = "painel-" + UUID.randomUUID() + "@arktall.demo";
        DemoDataSeeder seeder = new DemoDataSeeder(registrationService, personDirectory, platformAdminService,
                companyService, email, "senha-de-teste-123");
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        long companiesBefore = companyRepository.count();

        transactionTemplate.executeWithoutResult(status -> seeder.run(null));
        transactionTemplate.executeWithoutResult(status -> seeder.run(null));

        UUID personId = personDirectory.findIdByEmail(email).orElseThrow();
        assertThat(platformAdminService.findActive(personId)).isPresent();
        assertThat(companyRepository.count()).isEqualTo(companiesBefore + 1);
    }

    @Test
    void corsAllowsTheAppOriginsAndRejectsOthers() throws Exception {
        // As duas origens do Tauri 2 (Linux/macOS e Windows) e a da web — seção 4 do desenho técnico do MVP-1.
        for (String origin : List.of("tauri://localhost", "http://tauri.localhost", "http://localhost:5173")) {
            mockMvc.perform(options("/api/sessions")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "POST")
                            .header("Access-Control-Request-Headers", "content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin));
        }
        mockMvc.perform(options("/api/sessions")
                        .header("Origin", "https://site-malicioso.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listsOnlyThisCompanysPeopleWithEmailOverHttp() throws Exception {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        Person admin = personRepository.save(newPerson());
        Person colleague = personRepository.save(newPerson());
        Person outsider = personRepository.save(newPerson());
        UUID companyAId = UUID.randomUUID();
        UUID companyBId = UUID.randomUUID();
        transactionTemplate.executeWithoutResult(status -> {
            companyRepository.save(new Company(companyAId, "Empresa A", null, "00.000.010/0001-00", Instant.now()));
            companyRepository.save(new Company(companyBId, "Empresa B", null, "00.000.011/0001-00", Instant.now()));
            setCompanyContext(companyAId);
            membershipRepository.save(new Membership(UUID.randomUUID(), admin.getId(), companyAId,
                    MembershipType.EMPLOYEE, MembershipRole.ADMIN, null, null, LocalDate.now(), Instant.now()));
            membershipRepository.save(openMembership(colleague.getId(), companyAId));
        });
        transactionTemplate.executeWithoutResult(status -> {
            setCompanyContext(companyBId);
            membershipRepository.save(openMembership(outsider.getId(), companyBId));
        });

        mockMvc.perform(get("/api/companies/{companyId}/memberships", companyAId)
                        .header("Authorization", "Bearer " + accessTokenService.issue(admin.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].email").value(containsInAnyOrder(admin.getEmail(), colleague.getEmail())));

        // quem é só MEMBER não vê a lista de pessoas
        mockMvc.perform(get("/api/companies/{companyId}/memberships", companyAId)
                        .header("Authorization", "Bearer " + accessTokenService.issue(colleague.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void platformAdminSearchesCompaniesByNameOrTaxIdAndOthersCannot() throws Exception {
        Person admin = personRepository.save(newPerson());
        platformAdminRepository.save(new PlatformAdmin(UUID.randomUUID(), admin.getId(), admin.getId(), Instant.now()));
        Person someone = personRepository.save(newPerson());
        Company company = companyRepository.save(new Company(UUID.randomUUID(), "Padaria Pão Quente Ltda",
                "Pão Quente", "45.723.174/0001-10", Instant.now()));
        String adminToken = "Bearer " + accessTokenService.issue(admin.getId());

        // pelo nome fantasia, sem diferenciar maiúsculas
        mockMvc.perform(get("/api/companies").param("q", "pão QUENTE").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(company.getId().toString())));
        // pelo começo do CNPJ, digitado sem pontuação contra um CNPJ guardado com máscara
        mockMvc.perform(get("/api/companies").param("q", "45723174").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(company.getId().toString()));
        // busca curta demais é recusada: o Painel nunca devolve a lista inteira
        mockMvc.perform(get("/api/companies").param("q", "pa").header("Authorization", adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/companies").param("q", "Padaria")
                        .header("Authorization", "Bearer " + accessTokenService.issue(someone.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void contextLoadsAndMigrationsApplyCleanly() {
        // ddl-auto: validate já teria falhado o contexto inteiro se as entidades não batessem com o schema
        // real criado pelas migrations — chegar aqui já é a verificação.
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

    @Test
    @Transactional
    void platformAdminKeepsOneRowPerGrantButAllowsOnlyOneActive() {
        Person person = personRepository.saveAndFlush(newPerson());
        Person granter = personRepository.saveAndFlush(newPerson());

        PlatformAdmin first = platformAdminRepository.saveAndFlush(
                new PlatformAdmin(UUID.randomUUID(), person.getId(), granter.getId(), Instant.now()));
        first.revoke(granter.getId(), Instant.now());
        platformAdminRepository.saveAndFlush(first);
        // DEC-RH-19: reconceder depois da revogação cria linha nova e mantém a antiga.
        platformAdminRepository.saveAndFlush(
                new PlatformAdmin(UUID.randomUUID(), person.getId(), granter.getId(), Instant.now()));

        assertThat(platformAdminRepository.findAll())
                .filteredOn(grant -> grant.getPersonId().equals(person.getId()))
                .hasSize(2);
        assertThatThrownBy(() -> platformAdminRepository.saveAndFlush(
                new PlatformAdmin(UUID.randomUUID(), person.getId(), granter.getId(), Instant.now())))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_platform_admin_active_person");
    }

    @Test
    @Transactional
    void taxIdIsUniqueAmongCompaniesThatAreNotClosed() {
        companyRepository.saveAndFlush(newCompany("00.000.009/0001-00"));

        assertThatThrownBy(() -> companyRepository.saveAndFlush(newCompany("00.000.009/0001-00")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ux_company_tax_id");
    }

    @Test
    @Transactional
    void companyStatusRejectsCanceledAndAcceptsClosed() {
        Company company = companyRepository.saveAndFlush(newCompany("00.000.007/0001-00"));
        entityManager.createNativeQuery("update company set status = 'CLOSED' where id = :id")
                .setParameter("id", company.getId())
                .executeUpdate();

        assertThatThrownBy(() -> entityManager
                .createNativeQuery("update company set status = 'CANCELED' where id = :id")
                .setParameter("id", company.getId())
                .executeUpdate())
                .hasMessageContaining("company_status_check");
    }

    @Test
    void creationAndStatusChangeAreRecordedWithAuthorAndIsolatedByRls() {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        UUID platformAdminId = transactionTemplate.execute(status -> {
            Person admin = personRepository.save(newPerson());
            return platformAdminRepository.save(
                    new PlatformAdmin(UUID.randomUUID(), admin.getId(), admin.getId(), Instant.now())).getId();
        });

        // mesmo caminho do POST /api/companies: sem contexto de RLS vindo do filtro — o serviço aplica sozinho.
        UUID companyId = transactionTemplate.execute(status ->
                companyService.create("Empresa C", null, "11.222.333/0001-81", platformAdminId).getId());

        transactionTemplate.executeWithoutResult(status -> {
            setCompanyContext(companyId);
            companyService.changeStatus(companyId, CompanyStatus.CLOSED, "Cliente encerrou as atividades",
                    platformAdminId);
        });

        assertThat(companyRepository.findById(companyId)).get()
                .extracting(Company::getStatus).isEqualTo(CompanyStatus.CLOSED);

        List<CompanyStatusChange> withoutContext =
                transactionTemplate.execute(status -> companyStatusChangeRepository.findAll());
        assertThat(withoutContext).isEmpty();

        List<CompanyStatusChange> withContext = transactionTemplate.execute(status -> {
            setCompanyContext(companyId);
            return companyStatusChangeRepository.findByCompanyIdOrderByChangedAtAsc(companyId);
        });
        assertThat(withContext).extracting(CompanyStatusChange::getFromStatus)
                .containsExactly(null, CompanyStatus.ACTIVE);
        assertThat(withContext).extracting(CompanyStatusChange::getToStatus)
                .containsExactly(CompanyStatus.ACTIVE, CompanyStatus.CLOSED);
        assertThat(withContext.get(1).getReason()).isEqualTo("Cliente encerrou as atividades");

        // CLOSED é definitivo e libera o CNPJ: a mesma empresa voltando é um cadastro novo, com o mesmo CNPJ.
        UUID returningCompanyId = transactionTemplate.execute(status ->
                companyService.create("Empresa C", null, "11.222.333/0001-81", platformAdminId).getId());
        assertThat(returningCompanyId).isNotEqualTo(companyId);
        assertThat(withContext).extracting(CompanyStatusChange::getChangedByPlatformAdminId)
                .containsOnly(platformAdminId);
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
