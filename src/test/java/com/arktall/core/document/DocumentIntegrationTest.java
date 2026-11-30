package com.arktall.core.document;

import com.arktall.company.company.Company;
import com.arktall.company.company.CompanyRepository;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.membership.EndReason;
import com.arktall.membership.membership.Membership;
import com.arktall.membership.membership.MembershipRole;
import com.arktall.membership.membership.MembershipService;
import com.arktall.shared.events.OutboxProcessor;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Passo A2 contra o Postgres real: imutabilidade (RI-19 por gatilho), modelos da plataforma com FORCE, retenção. */
class DocumentIntegrationTest extends PostgresTestBase {

    static final byte[] PDF = "%PDF-1.4\n%doc\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private DocumentService documentService;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private DocumentTemplateRepository templateRepository;
    @Autowired
    private FileService fileService;
    @Autowired
    private MembershipService membershipService;
    @Autowired
    private OutboxProcessor outboxProcessor;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;

    @Test
    void documentContentIsImmutableButRetentionFieldsMayChange() {
        Fixture f = fixture();
        Document doc = upload(f, "ID_DOCUMENT", null);

        assertThatThrownBy(() -> inCompany(f.companyId, () -> entityManager.createNativeQuery(
                "update document set document_type_code = 'ASO' where id = :id")
                .setParameter("id", doc.getId()).executeUpdate())).hasStackTraceContaining("imutável");
        assertThatThrownBy(() -> inCompany(f.companyId, () -> entityManager.createNativeQuery(
                "delete from document where id = :id").setParameter("id", doc.getId()).executeUpdate()))
                .hasStackTraceContaining("só de acréscimo");
        inCompany(f.companyId, () -> entityManager.createNativeQuery(
                "update document set legal_hold = true where id = :id").setParameter("id", doc.getId())
                .executeUpdate());
    }

    @Test
    void correctionIsANewDocumentAndADocumentIsSupersededOnlyOnce() {
        Fixture f = fixture();
        Document first = upload(f, "PROOF_OF_ADDRESS", null);
        Document correction = upload(f, "PROOF_OF_ADDRESS", first.getId());

        assertThat(correction.getSupersedesDocumentId()).isEqualTo(first.getId());
        assertThat(inCompany(f.companyId, () -> documentRepository.findById(first.getId()).orElseThrow())
                .getFileId()).isEqualTo(first.getFileId());
        assertThatThrownBy(() -> upload(f, "PROOF_OF_ADDRESS", first.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void platformTemplatesAreReadableByEveryCompanyButNeverWrittenByTheApp() throws Exception {
        String code = "TEST_" + UUID.randomUUID().toString().substring(0, 8);
        // modelo da plataforma entra por fora do app (como numa migration), com superusuário
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword());
             PreparedStatement ps = c.prepareStatement("insert into document_template (id, company_id, code, "
                     + "version, name, document_type_code, body, created_at) values (gen_random_uuid(), null, ?, 1, "
                     + "'Teste', 'EQUIPMENT_TERM', '<p>oi</p>', now())")) {
            ps.setString(1, code);
            ps.executeUpdate();
        }
        Fixture a = fixture();
        Fixture b = fixture();
        assertThat(inCompany(a.companyId, () -> templateRepository.findActiveByCode(code))).hasSize(1);
        assertThat(inCompany(b.companyId, () -> templateRepository.findActiveByCode(code))).hasSize(1);

        assertThatThrownBy(() -> inCompany(a.companyId, () -> templateRepository.saveAndFlush(
                new DocumentTemplate(UUID.randomUUID(), null, code, 2, "Pirata", "EQUIPMENT_TERM", "<p>x</p>",
                        Instant.now())))).hasStackTraceContaining("row-level security");
        // a empresa cria o próprio modelo, e ele passa na frente do da plataforma só para ela
        inCompany(a.companyId, () -> templateRepository.saveAndFlush(new DocumentTemplate(UUID.randomUUID(),
                a.companyId, code, 1, "Da empresa", "EQUIPMENT_TERM", "<p>a</p>", Instant.now())));
        assertThat(inCompany(a.companyId, () -> documentService.activeTemplate(code).getCompanyId()))
                .isEqualTo(a.companyId);
        assertThat(inCompany(b.companyId, () -> documentService.activeTemplate(code).getCompanyId())).isNull();
    }

    @Test
    void terminationEventGivesDatesToDocumentsThatDependOnIt() {
        Fixture f = fixture();
        Document aso = upload(f, "ASO", null);
        Document id = upload(f, "ID_DOCUMENT", null);
        Document contract = upload(f, "EMPLOYMENT_CONTRACT", null);
        assertThat(aso.getRetainUntil()).isNull();

        LocalDate end = LocalDate.now().plusDays(30);
        inCompany(f.companyId, () -> membershipService.terminate(f.companyId, f.membershipId, end,
                EndReason.RESIGNATION));
        outboxProcessor.processCompany(f.companyId);

        Map<UUID, Document> after = inCompany(f.companyId, () -> documentRepository.findByMembershipId(
                f.membershipId).stream().collect(java.util.stream.Collectors.toMap(Document::getId, d -> d)));
        assertThat(after.get(aso.getId()).getRetainUntil()).isEqualTo(end.plusYears(20));
        assertThat(after.get(id.getId()).getRetainUntil()).isEqualTo(LocalDate.now().plusYears(5));
        assertThat(after.get(id.getId()).getRetentionBasisDate()).isEqualTo(end);
        assertThat(after.get(contract.getId()).getRetainUntil()).isNull();
    }

    private Document upload(Fixture f, String type, UUID supersedes) {
        return inCompany(f.companyId, () -> {
            StoredFile file = fileService.storeUpload(f.companyId, f.personId, "doc.pdf", PDF);
            return documentService.registerUploaded(f.companyId, f.membershipId, type, file, null, supersedes,
                    f.personId);
        });
    }

    private Fixture fixture() {
        UUID companyId = companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
        UUID personId = personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com",
                "hash", Instant.now())).getId();
        Membership m = inCompany(companyId, () -> membershipService.hireEmployee(personId, companyId,
                MembershipRole.MEMBER, null, LocalDate.now(), ContractTerms.clt("Dev", null, null), null));
        return new Fixture(companyId, personId, m.getId());
    }

    private record Fixture(UUID companyId, UUID personId, UUID membershipId) {
    }
}
