package com.arktall.admission;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Turma (fatia 3, DEC-RH-101): várias admissões numa transação, cada uma com o seu convite. */
class AdmissionGroupIntegrationTest extends AdmissionTestSupport {

    private static final String GROUPS = "/api/companies/{c}/admissions/groups";

    private static String body(String emailA, String emailB) {
        return """
                {"name":"Devs de janeiro",
                 "terms":{"employmentType":"CLT","jobTitle":"Dev","salaryAmount":9000,"weeklyHours":40,"startDate":"%s"},
                 "people":[{"name":"Ana Costa","email":"%s"},{"name":"Bruno Reis","email":"%s","startDate":"%s"}]}
                """.formatted(LocalDate.now().plusDays(20), emailA, emailB, LocalDate.now().plusDays(27));
    }

    @Test
    void groupCreatesOneAdmissionPerPersonWithItsOwnInvite() throws Exception {
        Org org = org();
        String a = "ana-" + UUID.randomUUID() + "@example.com";
        String b = "bruno-" + UUID.randomUUID() + "@example.com";
        String created = postAs(org.hr(), body(a, b), GROUPS, org.companyId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admissions", hasSize(2)))
                .andExpect(jsonPath("$.admissions[1].admission.startDate").value(LocalDate.now().plusDays(27).toString()))
                .andReturn().getResponse().getContentAsString();
        String groupId = JsonPath.read(created, "$.id");
        String first = JsonPath.read(created, "$.admissions[0].inviteLink");
        String second = JsonPath.read(created, "$.admissions[1].inviteLink");
        assertThat(first).isNotEqualTo(second);

        getAs(org.hr(), GROUPS + "/{g}", org.companyId(), groupId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Devs de janeiro"))
                .andExpect(jsonPath("$.admissions", hasSize(2)))
                .andExpect(jsonPath("$.admissions[*].groupId", everyItem(is(groupId))));
    }

    @Test
    void groupIsAllOrNothing() throws Exception {
        Org org = org();
        String taken = "taken-" + UUID.randomUUID() + "@example.com";
        String single = """
                {"inviteeName":"Já em andamento","inviteeEmail":"%s","employmentType":"CLT","startDate":"%s"}
                """.formatted(taken, LocalDate.now().plusDays(20));
        postAs(org.hr(), single, "/api/companies/{c}/admissions", org.companyId()).andExpect(status().isCreated());

        // A segunda pessoa já tem admissão aberta: a turma inteira é recusada, e a primeira não fica órfã.
        String fresh = "fresh-" + UUID.randomUUID() + "@example.com";
        postAs(org.hr(), body(fresh, taken), GROUPS, org.companyId()).andExpect(status().isUnprocessableEntity());
        getAs(org.hr(), "/api/companies/{c}/admissions", org.companyId())
                .andExpect(jsonPath("$[?(@.inviteeName == 'Ana Costa')]", hasSize(0)));

        // Repetido dentro da turma e turma de uma pessoa só também são recusados.
        postAs(org.hr(), body(fresh, fresh.toUpperCase()), GROUPS, org.companyId())
                .andExpect(status().isUnprocessableEntity());
        postAs(org.manager(), body(fresh, "x-" + fresh), GROUPS, org.companyId()).andExpect(status().isForbidden());
    }
}
