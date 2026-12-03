package com.arktall.admission;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A5 por HTTP: formulários da ficha, validações, máscara para o RH, sensível auditado, gestor bloqueado. */
class AdmissionRecordIntegrationTest extends AdmissionTestSupport {

    @Test
    void admitteeFillsTheRecordAndHrSeesItMasked() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        saveForm(org, admittee, started.admissionId(), "PERSONAL_DATA", PERSONAL_FORM)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[0].items[?(@.code == 'PERSONAL_DATA')].status")
                        .value(hasItem("SUBMITTED")));
        saveForm(org, admittee, started.admissionId(), "ESOCIAL_DIVERSITY", SENSITIVE_FORM)
                .andExpect(status().isOk());
        saveForm(org, admittee, started.admissionId(), "BANK_ACCOUNT", BANK_FORM).andExpect(status().isOk());

        // o próprio admitido lê tudo (pré-preenchimento), inclusive os sensíveis dele
        getAs(admittee, "/api/companies/{c}/my-admission/record", org.companyId())
                .andExpect(jsonPath("$.personal.cpf").value(VALID_CPF))
                .andExpect(jsonPath("$.personal.state").value("SP"))
                .andExpect(jsonPath("$.sensitive.raceColor").value("BROWN"));

        // RH: mascarado, sem sensíveis, sem auditoria
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}/record", org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masked").value(true))
                .andExpect(jsonPath("$.personal.cpf").value("***.982.247-**"))
                .andExpect(jsonPath("$.bankAccount.accountNumber").value("••••78-9"))
                .andExpect(jsonPath("$.sensitive").value(nullValue()));
        // RH: completo e sensível, auditado
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}/record/sensitive", org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.personal.cpf").value(VALID_CPF))
                .andExpect(jsonPath("$.sensitive.raceColor").value("BROWN"));
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("VIEW_SENSITIVE")))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("UPDATE_RECORD")));
        // auditoria guarda só os nomes dos campos, nunca o CPF
        Object leaked = inCompany(org.companyId(), () -> entityManager.createNativeQuery(
                "select count(*) from audit_log where details::text like :cpf")
                .setParameter("cpf", "%" + VALID_CPF + "%").getSingleResult());
        assertThat(leaked).isEqualTo(0L);

        // gestor nunca lê a ficha
        getAs(org.manager(), "/api/companies/{c}/admissions/{a}/record", org.companyId(), started.admissionId())
                .andExpect(status().isForbidden());
        getAs(org.manager(), "/api/companies/{c}/admissions/{a}/record/sensitive", org.companyId(),
                started.admissionId()).andExpect(status().isForbidden());
    }

    @Test
    void formsAreValidated() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        saveForm(org, admittee, started.admissionId(), "PERSONAL_DATA",
                PERSONAL_FORM.replace("529.982.247-25", "529.982.247-24"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.message").value("CPF inválido."));
        saveForm(org, admittee, started.admissionId(), "PERSONAL_DATA", "{\"fullName\":\"B\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("cpf")));
        saveForm(org, admittee, started.admissionId(), "ESOCIAL_DIVERSITY",
                "{\"raceColor\":\"BROWN\",\"hasDisability\":true}")
                .andExpect(status().isUnprocessableEntity());
        saveForm(org, admittee, started.admissionId(), "DEPENDENTS", "{\"noDependents\":false,\"dependents\":[]}")
                .andExpect(status().isUnprocessableEntity());
        saveForm(org, admittee, started.admissionId(), "DEPENDENTS", """
                {"noDependents":false,"dependents":[{"fullName":"Lia","birthDate":"2020-01-01",
                 "relationship":"CHILD","forIncomeTax":true,"forFamilyAllowance":true}]}""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("CPF")));
        saveForm(org, admittee, started.admissionId(), "DEPENDENTS", """
                {"noDependents":false,"dependents":[{"fullName":"Lia","birthDate":"2020-01-01","cpf":"52998224725",
                 "relationship":"CHILD","forIncomeTax":true,"forFamilyAllowance":true}]}""")
                .andExpect(status().isOk());
        // formulário num item que não é formulário
        saveForm(org, admittee, started.admissionId(), "ID_DOCUMENT", "{}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void admitteeCannotEditWhileHrReviews() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        inCompany(org.companyId(), () -> entityManager.createNativeQuery(
                "update admission set status = 'IN_REVIEW', submitted_at = now() where id = :a")
                .setParameter("a", started.admissionId()).executeUpdate());

        saveForm(org, admittee, started.admissionId(), "BENEFITS", BENEFITS_FORM)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("revisando")));
    }
}
