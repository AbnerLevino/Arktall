package com.arktall.core;

import com.arktall.company.Company;
import com.arktall.company.CompanyRepository;
import com.arktall.core.audit.AuditEntry;
import com.arktall.core.audit.AuditService;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.core.file.exception.FileRejectedException;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.shared.authorization.MemberContext;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A1: arquivos (DA-08) e auditoria só de acréscimo, contra o Postgres real. */
class FileAndAuditIntegrationTest extends PostgresTestBase {

    static final byte[] PDF = "%PDF-1.4\n%teste\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private FileService fileService;
    @Autowired
    private AuditService auditService;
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
    void auditLogRefusesUpdateDeleteAndTruncateEvenForTheTableOwner() {
        Org org = org();
        StoredFile file = upload(org.companyId, org.memberPerson, "rg.pdf", PDF);
        inCompany(org.companyId, () -> fileService.open(context(org, org.hrPerson), file.getId()));

        for (String sql : List.of("update audit_log set action = 'X'", "delete from audit_log",
                "truncate audit_log")) {
            assertThatThrownBy(() -> inCompany(org.companyId, () -> entityManager.createNativeQuery(sql)
                    .executeUpdate()))
                    .hasStackTraceContaining("só de acréscimo");
        }
    }

    @Test
    void downloadIsAuthorizedAuditedAndIsolatedBetweenCompanies() throws Exception {
        Org a = org();
        Org b = org();
        StoredFile fileOfA = upload(a.companyId, a.memberPerson, "../../etc/comprovante.pdf", PDF);
        assertThat(fileOfA.getOriginalName()).isEqualTo("comprovante.pdf");
        assertThat(fileOfA.getSha256()).isEqualTo(HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(PDF)));

        // HR da empresa A baixa e a leitura é auditada
        mockMvc.perform(get("/api/companies/{c}/files/{f}", a.companyId, fileOfA.getId())
                        .header("Authorization", bearer(a.hrPerson)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PDF));
        List<AuditEntry> trail = inCompany(a.companyId, () -> auditService.trail(a.companyId,
                FileService.ENTITY, fileOfA.getId()));
        assertThat(trail).extracting(AuditEntry::getAction).containsExactly("DOWNLOAD_FILE");

        // quem enviou baixa o próprio arquivo
        mockMvc.perform(get("/api/companies/{c}/files/{f}", a.companyId, fileOfA.getId())
                        .header("Authorization", bearer(a.memberPerson)))
                .andExpect(status().isOk());
        // outro colaborador comum da mesma empresa não vê (404, sem revelar que existe)
        mockMvc.perform(get("/api/companies/{c}/files/{f}", a.companyId, fileOfA.getId())
                        .header("Authorization", bearer(a.otherMemberPerson)))
                .andExpect(status().isNotFound());
        // HR da empresa B: pela URL da A não entra; pela URL da B o arquivo não existe
        mockMvc.perform(get("/api/companies/{c}/files/{f}", a.companyId, fileOfA.getId())
                        .header("Authorization", bearer(b.hrPerson)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/companies/{c}/files/{f}", b.companyId, fileOfA.getId())
                        .header("Authorization", bearer(b.hrPerson)))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadChecksRealTypeAndExplainsHeic() {
        Org org = org();
        byte[] heic = new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'h', 'e', 'i', 'c', 0, 0, 0, 0};
        byte[] fakePdf = "MZ isto é um executável".getBytes(StandardCharsets.US_ASCII);

        assertThatThrownBy(() -> upload(org.companyId, org.memberPerson, "foto.heic", heic))
                .isInstanceOf(FileRejectedException.class).hasMessageContaining("HEIC");
        assertThatThrownBy(() -> upload(org.companyId, org.memberPerson, "documento.pdf", fakePdf))
                .isInstanceOf(FileRejectedException.class).hasMessageContaining("PDF, JPEG ou PNG");
        assertThatThrownBy(() -> upload(org.companyId, org.memberPerson, "grande.pdf",
                new byte[(int) FileService.MAX_UPLOAD_BYTES + 1]))
                .isInstanceOf(FileRejectedException.class).hasMessageContaining("10 MB");
    }

    private StoredFile upload(UUID companyId, UUID personId, String name, byte[] content) {
        return inCompany(companyId, () -> fileService.storeUpload(companyId, personId, name, content));
    }

    private com.arktall.shared.authorization.MemberContext context(Org org, UUID personId) {
        return new com.arktall.shared.authorization.MemberContext(personId, org.companyId,
                entityManager.createQuery("select m from Membership m where m.personId = :p",
                        com.arktall.membership.Membership.class)
                        .setParameter("p", personId).getSingleResult());
    }

    private String bearer(UUID personId) {
        return "Bearer " + accessTokenService.issue(personId);
    }

    private Org org() {
        UUID companyId = companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
        UUID hr = person();
        UUID member = person();
        UUID other = person();
        inCompany(companyId, () -> {
            hire(companyId, hr, MembershipRole.HR);
            hire(companyId, member, MembershipRole.MEMBER);
            hire(companyId, other, MembershipRole.MEMBER);
        });
        return new Org(companyId, hr, member, other);
    }

    private void hire(UUID companyId, UUID personId, MembershipRole role) {
        membershipService.hireEmployee(personId, companyId, role, null, LocalDate.now(),
                ContractTerms.clt("Cargo", null, null), null);
    }

    private UUID person() {
        return personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com", "hash",
                Instant.now())).getId();
    }

    private record Org(UUID companyId, UUID hrPerson, UUID memberPerson, UUID otherMemberPerson) {
    }
}
