package com.arktall.identity.me;

import com.arktall.company.company.Company;
import com.arktall.company.company.CompanyRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.membership.Membership;
import com.arktall.membership.membership.MembershipRepository;
import com.arktall.membership.membership.MembershipRole;
import com.arktall.membership.membership.MembershipType;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo 0.5 (DEC-RH-54): a função do banco my_memberships e o GET /api/me que a usa. */
class MyMembershipsIntegrationTest extends PostgresTestBase {

    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private MembershipRepository membershipRepository;
    @Autowired
    private AccessTokenService accessTokenService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void personSeesOwnMembershipsAcrossCompaniesAndNothingElse() {
        Fixture f = fixture();

        List<Membership> ofA = inTransaction(() -> membershipRepository.findAllOfPerson(f.personA));
        List<Membership> ofB = inTransaction(() -> membershipRepository.findAllOfPerson(f.personB));

        assertThat(ofA).extracting(Membership::getCompanyId).containsExactlyInAnyOrder(f.companyX, f.companyY);
        assertThat(ofB).extracting(Membership::getPersonId).containsOnly(f.personB);
    }

    @Test
    void outsideTheFunctionThePolicyReleasesNothing() {
        fixture();

        // sem empresa e sem a função: falha fechado
        assertThat(inTransaction(() -> membershipRepository.findAll())).isEmpty();

        // depois de a função rodar, a configuração já foi desligada na mesma transação
        List<Membership> afterFunction = inTransaction(() -> {
            membershipRepository.findAllOfPerson(UUID.randomUUID());
            return membershipRepository.findAll();
        });
        assertThat(afterFunction).isEmpty();
    }

    @Test
    void meListsTheCompaniesOfTheAuthenticatedPerson() throws Exception {
        Fixture f = fixture();

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + accessTokenService.issue(f.personA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.person.id").value(f.personA.toString()))
                .andExpect(jsonPath("$.person.name").value("Pessoa A"))
                .andExpect(jsonPath("$.platformAdmin").value(false))
                .andExpect(jsonPath("$.companies[*].companyId")
                        .value(containsInAnyOrder(f.companyX.toString(), f.companyY.toString())))
                .andExpect(jsonPath("$.companies[*].membershipType").value(containsInAnyOrder("EMPLOYEE",
                        "CANDIDATE")));

        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void noJavaCodeTouchesTheCurrentPersonSetting() throws IOException {
        // Salvaguarda do DEC-RH-54: só a função do banco liga app.current_person_id.
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<Path> offenders = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> {
                        try {
                            return Files.readString(path).contains("app.current_person_id");
                        } catch (IOException ex) {
                            throw new IllegalStateException(ex);
                        }
                    })
                    .toList();
            assertThat(offenders).isEmpty();
        }
    }

    private Fixture fixture() {
        Person a = personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com",
                "Pessoa A", "hash", Instant.now()));
        Person b = personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com",
                "hash", Instant.now()));
        UUID x = companyRepository.save(new Company(UUID.randomUUID(), "X Ltda", null, uniqueTaxId(),
                Instant.now())).getId();
        UUID y = companyRepository.save(new Company(UUID.randomUUID(), "Y Ltda", null, uniqueTaxId(),
                Instant.now())).getId();
        inCompany(x, () -> {
            membershipRepository.save(new Membership(UUID.randomUUID(), a.getId(), x, MembershipType.EMPLOYEE,
                    MembershipRole.MEMBER, null, null, LocalDate.now(), Instant.now()));
            membershipRepository.save(new Membership(UUID.randomUUID(), b.getId(), x, MembershipType.EMPLOYEE,
                    MembershipRole.ADMIN, null, null, LocalDate.now(), Instant.now()));
        });
        inCompany(y, () -> membershipRepository.save(new Membership(UUID.randomUUID(), a.getId(), y,
                MembershipType.CANDIDATE, null, null, null, null, Instant.now())));
        return new Fixture(a.getId(), b.getId(), x, y);
    }

    static String uniqueTaxId() {
        return String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits())).substring(0, 14);
    }

    private record Fixture(UUID personA, UUID personB, UUID companyX, UUID companyY) {
    }
}
