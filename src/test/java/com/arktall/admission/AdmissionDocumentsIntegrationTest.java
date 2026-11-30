package com.arktall.admission;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A7 por HTTP: geração dos documentos com versão do modelo e snapshot; correção por substituição. */
class AdmissionDocumentsIntegrationTest extends AdmissionTestSupport {

    @Test
    void generatesFromTheDataKeepingTemplateVersionAndSnapshot() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);
        String generate = "/api/companies/{c}/admissions/{a}/documents/generate";

        postAs(org.hr(), "{}", generate, org.companyId(), started.admissionId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("Seus dados")));

        saveForm(org, admittee, started.admissionId(), "PERSONAL_DATA", PERSONAL_FORM).andExpect(status().isOk());
        String json = postAs(org.hr(), "{\"equipmentDescription\":\"Notebook Dell Latitude 5440, série ABC123\"}",
                generate, org.companyId(), started.admissionId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[*].items[?(@.code == 'EMPLOYMENT_CONTRACT')].status")
                        .value(hasItem("SUBMITTED")))
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("GENERATE_DOCUMENT")))
                .andReturn().getResponse().getContentAsString();
        List<String> generatedCodes = JsonPath.read(json,
                "$.sections[*].items[?(@.documents.length() > 0)].code");
        assertThat(generatedCodes).contains("EMPLOYMENT_CONTRACT", "REGISTRATION_SHEET", "EQUIPMENT_TERM");

        UUID contractItem = UUID.fromString(itemId(org, started.admissionId(), "EMPLOYMENT_CONTRACT"));
        Object[] row = (Object[]) inCompany(org.companyId(), () -> entityManager.createNativeQuery("""
                select d.template_version, d.data_snapshot::text, f.content_type, d.origin
                from document d join stored_file f on f.id = d.file_id where d.admission_item_id = :i""")
                .setParameter("i", contractItem).getSingleResult());
        assertThat(row[0]).isEqualTo(1);
        assertThat((String) row[1]).contains("Dev Backend").contains("R$ 8.500,00").contains("529.982.247-25");
        assertThat(row[2]).isEqualTo("application/pdf");
        assertThat(row[3]).isEqualTo("GENERATED");

        // o admitido baixa o contrato gerado para ler (documento do próprio vínculo)
        String fileId = JsonPath.<List<String>>read(json,
                "$.sections[*].items[?(@.code == 'EMPLOYMENT_CONTRACT')].documents[0].fileId").get(0);
        byte[] pdf = getAs(admittee, "/api/companies/{c}/files/{f}", org.companyId(), fileId)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");

        // regerar só o contrato = correção: novo documento substitui o anterior, que não muda
        String again = postAs(org.hr(), "{\"itemIds\":[\"" + contractItem + "\"]}", generate, org.companyId(),
                started.admissionId()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> docs = JsonPath.read(again,
                "$.sections[*].items[?(@.code == 'EMPLOYMENT_CONTRACT')].documents[*]");
        assertThat(docs).hasSize(2);
        assertThat(docs.get(1).get("supersedesDocumentId")).isEqualTo(docs.get(0).get("id"));

        // com o termo gerado, o admitido dá o aceite, ligado ao documento
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/acknowledge", org.companyId(),
                itemId(org, started.admissionId(), "EQUIPMENT_TERM")).andExpect(status().isOk());
        UUID equipmentItem = UUID.fromString(itemId(org, started.admissionId(), "EQUIPMENT_TERM"));
        Object ackDoc = inCompany(org.companyId(), () -> entityManager.createNativeQuery(
                "select acknowledged_document_id from admission_item where id = :i")
                .setParameter("i", equipmentItem).getSingleResult());
        assertThat(ackDoc).isNotNull();
    }
}
