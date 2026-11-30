package com.arktall.admission;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passo A6 por HTTP: upload por item (tipo, tamanho, sha256, substituição) e aceite com IP e navegador. */
class AdmissionFilesIntegrationTest extends AdmissionTestSupport {

    @Test
    void uploadChecksTypeAndSizeAndResendSupersedesThePreviousDocument() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.heic",
                new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'h', 'e', 'i', 'c', 0, 0, 0, 0})
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("HEIC")));
        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.pdf", "não sou pdf".getBytes())
                .andExpect(status().isUnprocessableEntity());
        // no MockMvc não há o limite do container (que no servidor responde 413 antes); a segunda barreira é o
        // FileService, que confere o tamanho de novo
        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.pdf", new byte[11 * 1024 * 1024])
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("10 MB")));
        // arquivo em item que não é de arquivo
        upload(org, admittee, started.admissionId(), "PERSONAL_DATA", "x.pdf", PDF)
                .andExpect(status().isUnprocessableEntity());

        upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg-frente.jpg", JPEG)
                .andExpect(status().isOk());
        String json = upload(org, admittee, started.admissionId(), "ID_DOCUMENT", "rg.pdf", PDF)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        List<Object> docs = JsonPath.read(json, "$.sections[*].items[?(@.code == 'ID_DOCUMENT')].documents[*]");
        assertThat(docs).hasSize(2);
        List<Boolean> superseded = JsonPath.read(json,
                "$.sections[*].items[?(@.code == 'ID_DOCUMENT')].documents[*].superseded");
        assertThat(superseded).containsExactly(true, false);
        UUID idItem = UUID.fromString(itemId(org, started.admissionId(), "ID_DOCUMENT"));
        Object sha = inCompany(org.companyId(), () -> entityManager.createNativeQuery("""
                select f.sha256 from stored_file f join document d on d.file_id = f.id
                where d.admission_item_id = :i and d.supersedes_document_id is not null""")
                .setParameter("i", idItem)
                .getSingleResult());
        assertThat(sha).isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(PDF)));

        // o admitido baixa o próprio arquivo; o colega não
        String fileId = JsonPath.<List<String>>read(json,
                "$.sections[*].items[?(@.code == 'ID_DOCUMENT')].documents[1].fileId").get(0);
        getAs(admittee, "/api/companies/{c}/files/{f}", org.companyId(), fileId).andExpect(status().isOk());
        getAs(org.member(), "/api/companies/{c}/files/{f}", org.companyId(), fileId).andExpect(status().isNotFound());
        getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), started.admissionId())
                .andExpect(jsonPath("$.timeline[*].action").value(hasItem("UPLOAD_FILE")));
    }

    @Test
    void acknowledgementRecordsIpAndBrowserAndTermsNeedTheGeneratedDocument() throws Exception {
        Org org = org();
        String email = "bea-" + UUID.randomUUID() + "@example.com";
        Started started = startClt(org, email);
        UUID admittee = accept(started, email);

        mockMvc.perform(post("/api/companies/{c}/my-admission/items/{i}/acknowledge", org.companyId(),
                                itemId(org, started.admissionId(), "PRIVACY_NOTICE"))
                        .header("Authorization", "Bearer " + accessTokenService.issue(admittee))
                        .header("User-Agent", "Mozilla/5.0 (iPhone) Teste")
                        .with(r -> {
                            r.setRemoteAddr("203.0.113.7");
                            return r;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[0].items[?(@.code == 'PRIVACY_NOTICE')].status")
                        .value(hasItem("SUBMITTED")));
        UUID privacyItem = UUID.fromString(itemId(org, started.admissionId(), "PRIVACY_NOTICE"));
        Object[] row = (Object[]) inCompany(org.companyId(), () -> entityManager.createNativeQuery(
                "select acknowledged_ip, acknowledged_user_agent, acknowledged_at from admission_item where id = :i")
                .setParameter("i", privacyItem)
                .getSingleResult());
        assertThat(row[0]).isEqualTo("203.0.113.7");
        assertThat(row[1]).isEqualTo("Mozilla/5.0 (iPhone) Teste");
        assertThat(row[2]).isNotNull();

        // termo de equipamento depende do documento gerado pelo RH (A7)
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/acknowledge", org.companyId(),
                itemId(org, started.admissionId(), "EQUIPMENT_TERM"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("ainda não gerou")));
    }
}
