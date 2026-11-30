package com.arktall.core.document;

import com.arktall.company.company.Company;
import com.arktall.company.company.CompanyRepository;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.membership.Membership;
import com.arktall.membership.membership.MembershipRole;
import com.arktall.membership.membership.MembershipService;
import com.arktall.shared.tenancy.CompanyScopedRunner;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A9: rotina de elegibilidade, guarda legal e descarte aprovado, por HTTP e contra o Postgres real. */
class RetentionIntegrationTest extends PostgresTestBase {

    @Autowired
    private RetentionJob retentionJob;
    @Autowired
    private CompanyScopedRunner runner;
    @Autowired
    private FileService fileService;
    @Autowired
    private DocumentService documentService;
    @Autowired
    private MembershipService membershipService;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private AccessTokenService accessTokenService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void routineMarksOnlyExpiredDocumentsWithoutLegalHoldAndAdminDisposes() throws Exception {
        Fixture f = fixture();
        Document expired = document(f, LocalDate.now().minusDays(1));
        Document held = document(f, LocalDate.now().minusDays(10));
        Document future = document(f, LocalDate.now().plusYears(1));
        String admin = "Bearer " + accessTokenService.issue(f.adminPerson);
        String hr = "Bearer " + accessTokenService.issue(f.hrPerson);
        String base = "/api/companies/" + f.companyId + "/documents/";

        mockMvc.perform(put(base + held.getId() + "/legal-hold").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hold\":true,\"reason\":\"Reclamação trabalhista 0001234-56\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.legalHold").value(true));

        retentionJob.run();

        mockMvc.perform(get(base + "retention").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(hasItem(expired.getId().toString())))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(held.getId().toString()))))
                .andExpect(jsonPath("$[*].id").value(not(hasItem(future.getId().toString()))));
        // só o ADMIN
        mockMvc.perform(get(base + "retention").header("Authorization", hr)).andExpect(status().isForbidden());
        mockMvc.perform(post(base + expired.getId() + "/dispose").header("Authorization", hr))
                .andExpect(status().isForbidden());

        // guarda legal bloqueia o descarte; documento no prazo também
        mockMvc.perform(post(base + held.getId() + "/dispose").header("Authorization", admin))
                .andExpect(status().isConflict());
        mockMvc.perform(post(base + future.getId() + "/dispose").header("Authorization", admin))
                .andExpect(status().isConflict());

        mockMvc.perform(post(base + expired.getId() + "/dispose").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.disposedAt").isNotEmpty());
        // conteúdo apagado, metadados mantidos; download não existe mais
        mockMvc.perform(get("/api/companies/" + f.companyId + "/files/" + expired.getFileId())
                .header("Authorization", admin)).andExpect(status().isNotFound());
        Object[] row = (Object[]) inCompany(f.companyId, () -> entityManager.createNativeQuery("""
                select f.content_deleted_at, d.disposed_by_membership_id from document d
                join stored_file f on f.id = d.file_id where d.id = :d""").setParameter("d", expired.getId())
                .getSingleResult());
        assertThat(row[0]).isNotNull();
        assertThat(row[1]).isNotNull();
        // descartado não muda mais (gatilho)
        mockMvc.perform(put(base + expired.getId() + "/legal-hold").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hold\":true,\"reason\":\"x\"}"))
                .andExpect(status().isConflict());
    }

    private Document document(Fixture f, LocalDate retainUntil) {
        Document doc = inCompany(f.companyId, () -> {
            StoredFile file = fileService.storeUpload(f.companyId, f.adminPerson, "doc.pdf",
                    "%PDF-1.4\n%r\n".getBytes(StandardCharsets.US_ASCII));
            return documentService.registerUploaded(f.companyId, f.membershipId, "ID_DOCUMENT", file, null, null,
                    f.adminPerson);
        });
        inCompany(f.companyId, () -> entityManager.createNativeQuery(
                "update document set retain_until = :d where id = :id").setParameter("d", retainUntil)
                .setParameter("id", doc.getId()).executeUpdate());
        return doc;
    }

    private Fixture fixture() {
        UUID companyId = companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
        UUID admin = person();
        UUID hr = person();
        Membership m = inCompany(companyId, () -> {
            membershipService.hireEmployee(hr, companyId, MembershipRole.HR, null, LocalDate.now(),
                    ContractTerms.clt("RH", null, null), null);
            return membershipService.hireEmployee(admin, companyId, MembershipRole.ADMIN, null, LocalDate.now(),
                    ContractTerms.clt("CEO", null, null), null);
        });
        return new Fixture(companyId, admin, hr, m.getId());
    }

    private UUID person() {
        return personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com", "hash",
                Instant.now())).getId();
    }

    private record Fixture(UUID companyId, UUID adminPerson, UUID hrPerson, UUID membershipId) {
    }
}
