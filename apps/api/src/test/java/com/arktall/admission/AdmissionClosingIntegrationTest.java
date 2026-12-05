package com.arktall.admission;

import com.arktall.membership.Membership;
import com.arktall.membership.MembershipType;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.shared.events.OutboxEvent;
import com.arktall.shared.events.OutboxEventRepository;
import com.arktall.shared.events.OutboxProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A8 por HTTP: pacote ao contador, conclusão numa transação, cancelamento. */
class AdmissionClosingIntegrationTest extends AdmissionTestSupport {

    @Autowired
    private ContractService contractService;
    @Autowired
    private OutboxEventRepository outboxRepository;
    @Autowired
    private OutboxProcessor outboxProcessor;

    @Test
    void conclusionIsBlockedWhileARequiredItemIsPending() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        fillAndSubmitClt(org, admittee, started.admissionId());

        postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/conclude", org.companyId(), started.admissionId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("Contrato de trabalho")));
        postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/export", org.companyId(), started.admissionId())
                .andExpect(status().isUnprocessableEntity());
        // nada mudou: o vínculo continua de candidato e não há contrato
        Membership m = membershipOf(org, admittee);
        assertThat(m.getType()).isEqualTo(MembershipType.CANDIDATE);
    }

    @Test
    void fullStoryExportsThePackageAndConcludesInOneTransaction() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        fillAndSubmitClt(org, admittee, started.admissionId());
        generateAndApproveAll(org, admittee, started.admissionId());

        byte[] zip = postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/export", org.companyId(),
                        started.admissionId())
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string("Content-Disposition", containsString("admissao-beatriz-souza")))
                .andReturn().getResponse().getContentAsByteArray();
        Map<String, String> entries = unzip(zip);
        assertThat(entries.keySet()).contains("ficha.csv", "dependentes.csv", "LEIA-ME.txt");
        assertThat(entries.keySet()).anyMatch(n -> n.startsWith("documentos/employment_contract-"));
        assertThat(entries.keySet()).anyMatch(n -> n.startsWith("documentos/aso-"));
        assertThat(entries.get("ficha.csv")).startsWith("﻿").contains("\"52998224725\"")
                .doesNotContain("raca_cor");
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.status").value("WITH_ACCOUNTANT"))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("EXPORT")));

        // contador apontou problema → volta à revisão → exporta de novo, agora com sensíveis (auditado)
        postAs(org.hr(), "{\"text\":\"Falta o PIS\"}", "/api/companies/{c}/admissions/{a}/reopen", org.companyId(),
                started.admissionId()).andExpect(jsonPath("$.status").value("IN_REVIEW"));
        byte[] withSensitive = postAs(org.hr(), null,
                "/api/companies/{c}/admissions/{a}/export?includeSensitive=true", org.companyId(),
                started.admissionId()).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(unzip(withSensitive).get("ficha.csv")).contains("raca_cor").contains("\"BROWN\"");

        // Registro (fatia 5): sem o recibo não conclui; o recibo fecha a tarefa com o prazo da véspera.
        postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/conclude", org.companyId(), started.admissionId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("recibo")));
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.registration.event").value("S-2200"))
                .andExpect(jsonPath("$.registration.status").value("OPEN"))
                .andExpect(jsonPath("$.registration.dueDate").value(LocalDate.now().plusDays(4).toString()));
        call(multipart("/api/companies/{c}/admissions/{a}/registration-receipt", org.companyId(),
                        started.admissionId())
                        .file(new MockMultipartFile("file", "recibo.pdf", "application/pdf", PDF)),
                org.hr(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registration.status").value("DONE"))
                .andExpect(jsonPath("$.journey.next.kind").value("CONCLUDE"));

        postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/conclude", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUDED"))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("CONCLUDE")));

        Membership hired = membershipOf(org, admittee);
        assertThat(hired.getType()).isEqualTo(MembershipType.EMPLOYEE);
        assertThat(hired.getJobTitle()).isEqualTo("Dev Backend");
        assertThat(hired.getDepartmentId()).isEqualTo(org.engineering());
        EmploymentContract contract = inCompany(org.companyId(), () -> contractService.findCurrent(hired.getId())
                .orElseThrow());
        assertThat(contract.getEmploymentType()).isEqualTo(EmploymentType.CLT);
        assertThat(contract.getSalaryAmount()).isEqualByComparingTo("8500.00");
        assertThat(contract.getValidFrom()).isEqualTo(LocalDate.now().plusDays(5));
        Object contractId = inCompany(org.companyId(), () -> entityManager.createNativeQuery(
                "select contract_id from admission where id = :a").setParameter("a", started.admissionId())
                .getSingleResult());
        assertThat(contractId).isEqualTo(contract.getId());

        List<String> types = inCompany(org.companyId(), () -> {
            List<String> all = new ArrayList<>();
            outboxRepository.findByAggregateIdOrderByOccurredAtAsc(hired.getId())
                    .forEach(e -> all.add(e.getEventType()));
            outboxRepository.findByAggregateIdOrderByOccurredAtAsc(started.admissionId())
                    .forEach(e -> all.add(e.getEventType()));
            return all;
        });
        assertThat(types).contains("PersonHired", "AdmissionStarted", "AdmissionConcluded");
        OutboxEvent personHired = inCompany(org.companyId(), () -> outboxRepository
                .findByAggregateIdOrderByOccurredAtAsc(hired.getId()).stream()
                .filter(e -> e.getEventType().equals("PersonHired")).findFirst().orElseThrow());
        assertThat(personHired.getPayload()).containsEntry("accessDueDate",
                LocalDate.now().plusDays(4).toString());

        // agora é colaborador: entra nas rotas de colaborador e não pode mais editar a admissão
        getAs(admittee, "/api/me").andExpect(jsonPath("$.companies[0].membershipType").value("EMPLOYEE"));
        saveForm(org, admittee, started.admissionId(), "BENEFITS", BENEFITS_FORM).andExpect(status().isConflict());
    }

    @Test
    void cancellingClosesTheCandidacyAndMovesDocumentsToEndOfPurpose() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.pdf", PDF).andExpect(status().isOk());

        postAs(org.hr(), "{\"text\":\"\"}", "/api/companies/{c}/admissions/{a}/cancel", org.companyId(),
                started.admissionId()).andExpect(status().isBadRequest());
        postAs(org.hr(), "{\"text\":\"Desistiu da vaga\"}", "/api/companies/{c}/admissions/{a}/cancel",
                org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Desistiu da vaga"));

        Membership closed = membershipOf(org, admittee);
        assertThat(closed.isActive()).isFalse();
        assertThat(closed.getEndDate()).isEqualTo(LocalDate.now());

        outboxProcessor.processCompany(org.companyId());
        Object[] retention = (Object[]) inCompany(org.companyId(), () -> entityManager.createNativeQuery("""
                select p.code, d.retain_until from document d join retention_policy p on p.id = d.retention_policy_id
                where d.membership_id = :m""").setParameter("m", closed.getId()).getSingleResult());
        assertThat(retention[0]).isEqualTo("CANDIDATE_END_OF_PURPOSE");
        assertThat(retention[1].toString()).isEqualTo(LocalDate.now().toString());

        // cancelada é terminal
        postAs(org.hr(), "{\"text\":\"de novo\"}", "/api/companies/{c}/admissions/{a}/cancel", org.companyId(),
                started.admissionId()).andExpect(status().isConflict());
    }

    private Membership membershipOf(Org org, UUID personId) {
        return inCompany(org.companyId(), () -> entityManager.createQuery(
                        "select m from Membership m where m.personId = :p and m.companyId = :c", Membership.class)
                .setParameter("p", personId).setParameter("c", org.companyId()).getSingleResult());
    }

    private static Map<String, String> unzip(byte[] zip) throws Exception {
        Map<String, String> entries = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entries;
    }
}
