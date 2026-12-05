package com.arktall.admission;

import com.arktall.shared.events.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fatia 4 (DEC-RH-91, DEC-RH-102, DEC-RH-110): conferir ao chegar, devolver em lote, anexo do RH no item. */
class AdmissionReturnBatchIntegrationTest extends AdmissionTestSupport {

    private static final String ADM = "/api/companies/{c}/admissions/{a}";

    @Autowired
    private OutboxEventRepository outboxRepository;

    @Test
    void hrReviewsAsItemsArriveAndReturnsThemInOneBatch() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.pdf", PDF).andExpect(status().isOk());
        upload(org, admittee, started.admissionId(), "PROOF_OF_ADDRESS", "conta.pdf", PDF).andExpect(status().isOk());
        String id = itemId(org, started.admissionId(), "ID_DOCUMENT");
        String address = itemId(org, started.admissionId(), "PROOF_OF_ADDRESS");

        // A pessoa ainda preenche, mas o RH já confere o que chegou: o caminho mostra trabalho do RH.
        getAs(org.hr(), ADM, org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.status").value("AWAITING_ADMITTEE"))
                .andExpect(jsonPath("$.journey.next.kind").value("REVIEW"));

        // Marcar não muda nada para a pessoa.
        putAs(org.hr(), "{\"text\":\"Foto ilegível\"}", ADM + "/items/{i}/return-mark", org.companyId(),
                started.admissionId(), id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ID_DOCUMENT')].returnDraft")
                        .value(hasItem("Foto ilegível")));
        putAs(org.hr(), "{\"text\":\"Mais de 90 dias\"}", ADM + "/items/{i}/return-mark", org.companyId(),
                started.admissionId(), address).andExpect(status().isOk());
        getAs(admittee, "/api/companies/{c}/my-admission", org.companyId())
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ID_DOCUMENT')].status").value(hasItem("SUBMITTED")))
                .andExpect(jsonPath("$.sections[*].items[*].returnDraft").value(not(hasItem("Foto ilegível"))));

        // Desmarcar um e enviar o lote: só o outro volta, com o motivo, e um evento só.
        call(delete(ADM + "/items/{i}/return-mark", org.companyId(), started.admissionId(), address), org.hr(), null)
                .andExpect(status().isOk());
        postAs(org.hr(), null, ADM + "/return-batch", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWAITING_ADMITTEE"))
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ID_DOCUMENT')].status").value(hasItem("RETURNED")))
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ID_DOCUMENT')].returnComment")
                        .value(hasItem("Foto ilegível")))
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'PROOF_OF_ADDRESS')].status")
                        .value(hasItem("SUBMITTED")));
        postAs(org.hr(), null, ADM + "/return-batch", org.companyId(), started.admissionId())
                .andExpect(status().isUnprocessableEntity());

        List<String> types = inCompany(org.companyId(), () -> outboxRepository
                .findByAggregateIdOrderByOccurredAtAsc(started.admissionId()).stream()
                .map(e -> e.getEventType()).toList());
        assertThat(types).containsOnlyOnce(AdmissionEvents.ITEMS_RETURNED);

        // A mensagem pronta: sem o motivo nem o documento (DEC-RH-89), com o link de entrada.
        getAs(org.hr(), ADM + "/return-message", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.subject").value(containsString("1 item da sua admissão")))
                .andExpect(jsonPath("$.html").value(containsString("/admissao")))
                .andExpect(jsonPath("$.html").value(not(containsString("ilegível"))))
                .andExpect(jsonPath("$.text").value(containsString("Olá, Beatriz!")));
        getAs(org.manager(), ADM + "/return-message", org.companyId(), started.admissionId())
                .andExpect(status().isForbidden());
    }

    @Test
    void hrAttachesADocumentThatArrivedOutsideAndItIsMarkedAsSuch() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        accept(started, email);
        String aso = itemId(org, started.admissionId(), "ASO");
        var request = multipart(ADM + "/items/{i}/files", org.companyId(), started.admissionId(), aso)
                .file(new MockMultipartFile("file", "aso.pdf", "application/pdf", PDF));
        call(request, org.hr(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ASO')].status").value(hasItem("SUBMITTED")))
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ASO')].submittedBy").value(hasItem("HR")));
    }
}
