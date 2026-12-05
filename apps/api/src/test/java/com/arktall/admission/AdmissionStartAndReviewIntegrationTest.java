package com.arktall.admission;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A4 por HTTP: iniciar, itens pelo tipo, convite, posse da admissão, gestor, envio e revisão. */
class AdmissionStartAndReviewIntegrationTest extends AdmissionTestSupport {

    @Test
    void hrStartsAndItemsComeFromTheContractTypeCatalog() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);

        getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWAITING_ADMITTEE"))
                .andExpect(jsonPath("$.salaryAmount").value(8500.00))
                .andExpect(jsonPath("$.inviteeEmail").value(email))
                .andExpect(jsonPath("$.invite.state").value("VALID"))
                .andExpect(jsonPath("$.sections[0].section").value("PERSONAL"))
                .andExpect(jsonPath("$.sections[*].items[*].code").value(hasItem("ASO")))
                .andExpect(jsonPath("$.sections[*].items[*].code").value(not(hasItem("CNPJ_CARD"))))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("CREATE")))
                // O caminho (DEC-RH-99) vem pronto na resposta: CLT com as seis etapas, esperando o aceite.
                .andExpect(jsonPath("$.journey.steps[*].code").value(contains("PROPOSAL", "COLLECTION",
                        "MEDICAL_EXAM", "SIGNATURES", "REGISTRATION", "FIRST_DAY")))
                .andExpect(jsonPath("$.journey.current").value("PROPOSAL"))
                .andExpect(jsonPath("$.journey.next.kind").value("WAIT_ACCEPTANCE"))
                .andExpect(jsonPath("$.journey.steps[?(@.code == 'REGISTRATION')].legalBasis").value(hasItem("S-2200")));

        // mesma pessoa duas vezes não
        postAs(org.hr(), """
                {"inviteeName":"B","inviteeEmail":"%s","employmentType":"CLT","startDate":"2027-01-04"}
                """.formatted(email.toUpperCase()), "/api/companies/{c}/admissions", org.companyId())
                .andExpect(status().isUnprocessableEntity());
        // estágio sem data de fim não
        postAs(org.hr(), """
                {"inviteeName":"E","inviteeEmail":"e-%s@example.com","employmentType":"INTERN","startDate":"2027-01-04"}
                """.formatted(UUID.randomUUID()), "/api/companies/{c}/admissions", org.companyId())
                .andExpect(status().isUnprocessableEntity());
        // colaborador comum não inicia
        postAs(org.member(), """
                {"inviteeName":"X","inviteeEmail":"x@example.com","employmentType":"CLT","startDate":"2027-01-04"}
                """, "/api/companies/{c}/admissions", org.companyId()).andExpect(status().isForbidden());
    }

    @Test
    void admitteeSeesOnlyTheirOwnAdmissionAndManagerSeesWithoutSalary() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        getAs(admittee, "/api/me").andExpect(jsonPath("$.companies[0].membershipType").value("CANDIDATE"));
        getAs(admittee, "/api/companies/{c}/my-admission", org.companyId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(started.admissionId().toString()))
                .andExpect(jsonPath("$.inviteAccepted").value(true))
                .andExpect(jsonPath("$.timeline").isEmpty())
                .andExpect(jsonPath("$.inviteeEmail").value(nullValue()));
        // o admitido não entra nas rotas do RH
        getAs(admittee, "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(status().isForbidden());
        // outra admitida da mesma empresa vê só a dela
        String otherEmail = "carla-" + UUID.randomUUID() + "@example.com";
        Started other = startClt(org, otherEmail);
        UUID otherAdmittee = accept(other, otherEmail);
        getAs(otherAdmittee, "/api/companies/{c}/my-admission", org.companyId())
                .andExpect(jsonPath("$.id").value(other.admissionId().toString()));
        // colega sem admissão: 404
        getAs(org.member(), "/api/companies/{c}/my-admission", org.companyId()).andExpect(status().isNotFound());

        // gestor do departamento vê, sem salário e sem e-mail; gestor de outro departamento não vê
        getAs(org.manager(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaryAmount").value(nullValue()))
                .andExpect(jsonPath("$.inviteeEmail").value(nullValue()))
                .andExpect(jsonPath("$.timeline").isEmpty());
        getAs(org.otherManager(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(status().isNotFound());
        getAs(org.otherManager(), "/api/companies/{c}/admissions", org.companyId())
                .andExpect(jsonPath("$.length()").value(0));
        getAs(org.manager(), "/api/companies/{c}/admissions", org.companyId())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void submitNeedsTheAdmitteeItemsAndReviewMovesTheStates() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        postAs(admittee, null, "/api/companies/{c}/my-admission/submit", org.companyId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("Seus dados")));

        // simula o preenchimento (os endpoints do admitido chegam nos passos A5/A6)
        inCompany(org.companyId(), () -> entityManager.createNativeQuery("""
                update admission_item i set status = 'SUBMITTED', submitted_at = now()
                from admission_requirement r
                where r.id = i.requirement_id and i.admission_id = :a and r.kind <> 'GENERATED_DOCUMENT'""")
                .setParameter("a", started.admissionId()).executeUpdate());
        postAs(admittee, null, "/api/companies/{c}/my-admission/submit", org.companyId())
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_REVIEW"));

        String asoItem = itemId(org, started.admissionId(), "ASO");
        String idItem = itemId(org, started.admissionId(), "ID_DOCUMENT");
        String cpfItem = itemId(org, started.admissionId(), "CPF_DOCUMENT");
        String base = "/api/companies/{c}/admissions/{a}/items/{i}/";
        postAs(org.hr(), null, base + "approve", org.companyId(), started.admissionId(), idItem)
                .andExpect(status().isOk());
        // dispensa sem motivo não; com motivo sim
        postAs(org.hr(), "{\"text\":\" \"}", base + "waive", org.companyId(), started.admissionId(), cpfItem)
                .andExpect(status().isBadRequest());
        postAs(org.hr(), "{\"text\":\"CPF já está na CNH\"}", base + "waive", org.companyId(),
                started.admissionId(), cpfItem).andExpect(status().isOk());
        postAs(org.hr(), "{\"text\":\"Foto ilegível, envie de novo\"}", base + "return", org.companyId(),
                started.admissionId(), asoItem)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("RETURN")));
        // gestor não revisa
        postAs(org.manager(), null, base + "approve", org.companyId(), started.admissionId(), asoItem)
                .andExpect(status().isForbidden());
        // o admitido vê o comentário do item devolvido
        getAs(admittee, "/api/companies/{c}/my-admission", org.companyId())
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ASO')].returnComment")
                        .value(hasItem("Foto ilegível, envie de novo")));
    }
}
