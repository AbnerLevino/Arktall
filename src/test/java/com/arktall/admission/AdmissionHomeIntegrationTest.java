package com.arktall.admission;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A10: cards do Início por papel. */
class AdmissionHomeIntegrationTest extends AdmissionTestSupport {

    @Test
    void cardsDependOnTheRole() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        fillAndSubmitClt(org, admittee, started.admissionId());

        getAs(org.hr(), "/api/companies/{c}/home/admissions", org.companyId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.awaitingReview").value(1))
                .andExpect(jsonPath("$.startingSoon[0].name").value("Beatriz Souza"))
                .andExpect(jsonPath("$.startingSoon[0].pendingItems").isNumber());
        getAs(org.manager(), "/api/companies/{c}/home/admissions", org.companyId())
                .andExpect(jsonPath("$.awaitingReview").value(0))
                .andExpect(jsonPath("$.arrivingInMyTeam[0].name").value("Beatriz Souza"))
                .andExpect(jsonPath("$.arrivingInMyTeam[0].jobTitle").value("Dev Backend"));
        getAs(org.otherManager(), "/api/companies/{c}/home/admissions", org.companyId())
                .andExpect(jsonPath("$.arrivingInMyTeam.length()").value(0));
        getAs(org.member(), "/api/companies/{c}/home/admissions", org.companyId())
                .andExpect(jsonPath("$.startingSoon.length()").value(0))
                .andExpect(jsonPath("$.arrivingInMyTeam.length()").value(0));
        // o admitido (CANDIDATE) não entra nas rotas de colaborador
        getAs(admittee, "/api/companies/{c}/home/admissions", org.companyId()).andExpect(status().isForbidden());
    }
}
