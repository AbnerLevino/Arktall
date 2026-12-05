package com.arktall.admission;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Combos de contrato e cargos (fatia 2, DEC-RH-100), contra Postgres real. */
class ContractComboIntegrationTest extends AdmissionTestSupport {

    private static final String COMBOS = "/api/companies/{c}/contract-combos";

    @Test
    void combosComeFromTheRulesWithLawLockedSteps() throws Exception {
        Org org = org();
        getAs(org.hr(), COMBOS, org.companyId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[?(@.employmentType == 'CONTRACTOR')].steps[*].code")
                        .value(contains("PROPOSAL", "COLLECTION", "SIGNATURES", "FIRST_DAY")))
                .andExpect(jsonPath("$[?(@.employmentType == 'CLT')].steps[?(@.code == 'MEDICAL_EXAM')].mode")
                        .value(hasItem("REQUIRED")))
                .andExpect(jsonPath("$[?(@.employmentType == 'INTERN')].steps[?(@.code == 'MEDICAL_EXAM')].active")
                        .value(hasItem(false)))
                .andExpect(jsonPath("$[?(@.employmentType == 'INTERN')].requirements[*].code")
                        .value(not(hasItem("ASO"))))
                .andExpect(jsonPath("$[?(@.employmentType == 'CLT_TRIAL')].trialFirstDays").value(hasItem(45)));

        // O gestor não vê a configuração do RH.
        getAs(org.manager(), COMBOS, org.companyId()).andExpect(status().isForbidden());
    }

    @Test
    void companyTurnsOnTheInternExamButCannotTurnOffWhatTheLawRequires() throws Exception {
        Org org = org();
        putAs(org.hr(), "{\"enabled\":true,\"medicalExam\":false}", COMBOS + "/{t}", org.companyId(), "CLT")
                .andExpect(status().isUnprocessableEntity());
        putAs(org.hr(), "{\"enabled\":true,\"trialFirstDays\":60,\"trialSecondDays\":40}", COMBOS + "/{t}",
                org.companyId(), "CLT_TRIAL").andExpect(status().isUnprocessableEntity());

        putAs(org.hr(), "{\"enabled\":true,\"medicalExam\":true}", COMBOS + "/{t}", org.companyId(), "INTERN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[?(@.code == 'MEDICAL_EXAM')].active").value(hasItem(true)))
                .andExpect(jsonPath("$.requirements[*].code").value(hasItem("ASO")));

        // A admissão de estágio nasce com o ASO e com a etapa de exame no caminho.
        String body = """
                {"inviteeName":"Igor Lima","inviteeEmail":"igor-%s@example.com","employmentType":"INTERN",
                 "jobTitle":"Estagiário","salaryAmount":1500,"weeklyHours":30,"startDate":"%s","endDate":"%s"}
                """.formatted(UUID.randomUUID(), LocalDate.now().plusDays(10), LocalDate.now().plusMonths(12));
        postAs(org.hr(), body, "/api/companies/{c}/admissions", org.companyId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admission.sections[*].items[*].code").value(hasItem("ASO")))
                .andExpect(jsonPath("$.admission.journey.steps[*].code").value(hasItem("MEDICAL_EXAM")))
                .andExpect(jsonPath("$.admission.journey.steps[?(@.code == 'REGISTRATION')].legalBasis")
                        .value(hasItem("S-2300")));
    }

    @Test
    void disabledComboBlocksNewAdmissions() throws Exception {
        Org org = org();
        putAs(org.hr(), "{\"enabled\":false}", COMBOS + "/{t}", org.companyId(), "CONTRACTOR")
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        String body = """
                {"inviteeName":"Paula PJ","inviteeEmail":"paula-%s@example.com","employmentType":"CONTRACTOR",
                 "contractValue":12000,"startDate":"%s"}
                """.formatted(UUID.randomUUID(), LocalDate.now().plusDays(10));
        postAs(org.hr(), body, "/api/companies/{c}/admissions", org.companyId())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void positionsAreAListAndTheAdmissionTakesTheNameAndLevel() throws Exception {
        Org org = org();
        String created = postAs(org.hr(), "{\"name\":\"Dev backend\",\"family\":\"Desenvolvimento\"}",
                "/api/companies/{c}/job-positions", org.companyId())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String positionId = JsonPath.read(created, "$.id");
        postAs(org.hr(), "{\"name\":\"dev BACKEND\"}", "/api/companies/{c}/job-positions", org.companyId())
                .andExpect(status().isConflict());
        getAs(org.member(), "/api/companies/{c}/job-positions", org.companyId())
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].family").value("Desenvolvimento"));

        String body = """
                {"inviteeName":"Rafa","inviteeEmail":"rafa-%s@example.com","employmentType":"CLT",
                 "jobPositionId":"%s","jobLevel":"MID","salaryAmount":9000,"weeklyHours":40,"startDate":"%s"}
                """.formatted(UUID.randomUUID(), positionId, LocalDate.now().plusDays(10));
        postAs(org.hr(), body, "/api/companies/{c}/admissions", org.companyId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admission.jobTitle").value("Dev backend"))
                .andExpect(jsonPath("$.admission.jobPositionId").value(positionId))
                .andExpect(jsonPath("$.admission.jobLevel").value("MID"));
    }
}
