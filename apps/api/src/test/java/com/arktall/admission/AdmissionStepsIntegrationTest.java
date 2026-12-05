package com.arktall.admission;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fatia 5 (DEC-RH-99, DEC-RH-111): exame com resultado, assinatura travada sem ASO apto, aceite antes de aprovar. */
class AdmissionStepsIntegrationTest extends AdmissionTestSupport {

    private static final String ADM = "/api/companies/{c}/admissions/{a}";

    @Test
    void nobodySignsWithoutAFitAsoAndHrApprovesOnlySignedDocuments() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        fillAndSubmitClt(org, admittee, started.admissionId());

        // ASO enviado, mas sem resultado: o RH não aprova o ASO direto.
        postAs(org.hr(), null, ADM + "/items/{i}/approve", org.companyId(), started.admissionId(),
                itemId(org, started.admissionId(), "ASO"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("apto")));

        // Agenda e documentos gerados; a pessoa ainda não pode assinar (sem apto).
        putAs(org.hr(), "{\"clinic\":\"Clínica Centro\",\"scheduledAt\":\"2026-12-20T13:00:00Z\"}",
                ADM + "/medical-exam", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exam.clinic").value("Clínica Centro"));
        postAs(org.hr(), "{}", ADM + "/documents/generate", org.companyId(), started.admissionId())
                .andExpect(status().isOk());
        String json = getAs(org.hr(), ADM, org.companyId(), started.admissionId()).andReturn().getResponse()
                .getContentAsString();
        List<String> toSign = JsonPath.read(json, "$.sections[*].items[?(@.awaitingSignature == true)].id");
        String contract = toSign.get(0);
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/sign", org.companyId(), contract)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("NR-7")));

        // Inapto continua travando; apto aprova o ASO e libera.
        postAs(org.hr(), "{\"result\":\"UNFIT\"}", ADM + "/medical-exam/result", org.companyId(),
                started.admissionId()).andExpect(status().isOk());
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/sign", org.companyId(), contract)
                .andExpect(status().isUnprocessableEntity());
        postAs(org.hr(), "{\"result\":\"FIT\"}", ADM + "/medical-exam/result", org.companyId(),
                started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exam.result").value("FIT"))
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'ASO')].status").value(hasItem("APPROVED")));

        // Sem o aceite, o RH não aprova o contrato; depois do aceite, aprova.
        postAs(org.hr(), null, ADM + "/items/{i}/approve", org.companyId(), started.admissionId(), contract)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("aceitou")));
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/sign", org.companyId(), contract)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[*].items[?(@.id == '" + contract + "')].awaitingSignature")
                        .value(hasItem(false)));
        postAs(org.hr(), null, ADM + "/items/{i}/approve", org.companyId(), started.admissionId(), contract)
                .andExpect(status().isOk());

        // O gestor não vê o resultado do exame (dado de saúde).
        getAs(org.manager(), ADM, org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.exam.clinic").value("Clínica Centro"))
                .andExpect(jsonPath("$.exam.result").doesNotExist());
    }
}
