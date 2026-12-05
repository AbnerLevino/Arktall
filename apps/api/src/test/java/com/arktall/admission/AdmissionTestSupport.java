package com.arktall.admission;

import com.arktall.company.Company;
import com.arktall.company.CompanyRepository;
import com.arktall.company.department.Department;
import com.arktall.company.department.DepartmentManager;
import com.arktall.company.department.DepartmentManagerRepository;
import com.arktall.company.department.DepartmentRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.support.PostgresTestBase;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Base dos testes de admissão por HTTP: empresa com RH, gestor e departamento; helpers de requisição. */
abstract class AdmissionTestSupport extends PostgresTestBase {

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected AccessTokenService accessTokenService;
    @Autowired
    protected CompanyRepository companyRepository;
    @Autowired
    protected PersonRepository personRepository;
    @Autowired
    protected DepartmentRepository departmentRepository;
    @Autowired
    protected DepartmentManagerRepository departmentManagerRepository;
    @Autowired
    protected MembershipService membershipService;

    protected Org org() {
        UUID companyId = companyRepository.save(new Company(UUID.randomUUID(), "Arktall Ltda", "Arktall",
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
        UUID hr = person("rh");
        UUID manager = person("gestor");
        UUID otherManager = person("outro-gestor");
        UUID member = person("colega");
        return inCompany(companyId, () -> {
            Department eng = departmentRepository.save(new Department(UUID.randomUUID(), companyId, "Engenharia",
                    null));
            Department sales = departmentRepository.save(new Department(UUID.randomUUID(), companyId, "Comercial",
                    null));
            hire(companyId, hr, MembershipRole.HR, null);
            Membership m = hire(companyId, manager, MembershipRole.MANAGER, eng.getId());
            Membership om = hire(companyId, otherManager, MembershipRole.MANAGER, sales.getId());
            hire(companyId, member, MembershipRole.MEMBER, eng.getId());
            departmentManagerRepository.save(new DepartmentManager(UUID.randomUUID(), eng.getId(), m.getId(),
                    companyId, Instant.now()));
            departmentManagerRepository.save(new DepartmentManager(UUID.randomUUID(), sales.getId(), om.getId(),
                    companyId, Instant.now()));
            return new Org(companyId, hr, manager, otherManager, member, eng.getId(), m.getId());
        });
    }

    protected Membership hire(UUID companyId, UUID personId, MembershipRole role, UUID departmentId) {
        return membershipService.hireEmployee(personId, companyId, role, departmentId, LocalDate.now(),
                ContractTerms.clt("Cargo", null, null), null);
    }

    protected UUID person(String prefix) {
        return personFor(prefix + "-" + UUID.randomUUID() + "@example.com", null);
    }

    protected UUID personFor(String email, String name) {
        return personRepository.save(new Person(UUID.randomUUID(), email, name, "hash", Instant.now())).getId();
    }

    /** RH inicia uma admissão CLT na Engenharia; devolve (admissionId, link). */
    protected Started startClt(Org org, String email) throws Exception {
        String body = """
                {"inviteeName":"Beatriz Souza","inviteeEmail":"%s","employmentType":"CLT","jobTitle":"Dev Backend",
                 "salaryAmount":8500.00,"weeklyHours":40,"startDate":"%s","departmentId":"%s",
                 "managerMembershipId":"%s","firstDayNotes":"Chegar às 9h, procurar a Ana."}
                """.formatted(email, LocalDate.now().plusDays(5), org.engineering(), org.managerMembership());
        String json = call(post("/api/companies/{c}/admissions", org.companyId()), org.hr(), body)
                .andReturn().getResponse().getContentAsString();
        return new Started(UUID.fromString(JsonPath.read(json, "$.admission.id")),
                JsonPath.read(json, "$.inviteLink"));
    }

    /** O admitido aceita o link: devolve o personId dele. */
    protected UUID accept(Started started, String email) throws Exception {
        UUID personId = personFor(email, "Beatriz");
        String token = started.link().substring(started.link().lastIndexOf('/') + 1);
        call(post("/api/invites/accept"), personId, "{\"token\":\"" + token + "\"}");
        return personId;
    }

    protected ResultActions call(MockHttpServletRequestBuilder request, UUID personId, String body)
            throws Exception {
        if (personId != null) {
            request.header("Authorization", "Bearer " + accessTokenService.issue(personId));
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    protected ResultActions getAs(UUID personId, String url, Object... vars) throws Exception {
        return call(get(url, vars), personId, null);
    }

    protected ResultActions postAs(UUID personId, String body, String url, Object... vars) throws Exception {
        return call(post(url, vars), personId, body);
    }

    protected ResultActions putAs(UUID personId, String body, String url, Object... vars) throws Exception {
        return call(put(url, vars), personId, body);
    }

    protected String itemId(Org org, UUID admissionId, String code) throws Exception {
        String json = getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), admissionId)
                .andReturn().getResponse().getContentAsString();
        net.minidev.json.JSONArray ids = JsonPath.read(json, "$.sections[*].items[?(@.code == '" + code + "')].id");
        return (String) ids.get(0);
    }

    static final String VALID_CPF = "52998224725";

    static final String PERSONAL_FORM = """
            {"fullName":"Beatriz Souza","birthDate":"1998-04-12","cpf":"529.982.247-25","postalCode":"01310-100",
             "street":"Av. Paulista","number":"1000","district":"Bela Vista","city":"São Paulo","state":"sp",
             "phone":"11999990000","maritalStatus":"SINGLE","motherName":"Maria Souza","pisNis":"12345678901"}
            """;
    static final String SENSITIVE_FORM = "{\"raceColor\":\"BROWN\",\"hasDisability\":false}";
    static final String BANK_FORM = """
            {"bankCode":"260","branch":"0001","accountNumber":"12345678-9","accountType":"CHECKING",
             "pixKey":"bea@example.com"}
            """;
    static final String DEPENDENTS_FORM = "{\"noDependents\":true,\"dependents\":[]}";
    static final String BENEFITS_FORM = "{\"transportVoucherOptIn\":true}";

    /** Formulário de um item pelo código do catálogo. */
    protected ResultActions saveForm(Org org, UUID admittee, UUID admissionId,
                                                                          String code, String body) throws Exception {
        return putAs(admittee, body, "/api/companies/{c}/my-admission/items/{i}/form", org.companyId(),
                itemId(org, admissionId, code));
    }

    static final byte[] PDF = "%PDF-1.4\n%arktall teste\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    static final byte[] JPEG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I',
            'F'};

    /** Envio de arquivo de um item pelo admitido. */
    protected ResultActions upload(Org org, UUID admittee, UUID admissionId,
                                                                        String code, String name, byte[] content)
            throws Exception {
        var request = multipart("/api/companies/{c}/my-admission/items/{i}/files", org.companyId(),
                        itemId(org, admissionId, code))
                .file(new MockMultipartFile("file", name, "application/octet-stream",
                        content));
        return call(request, admittee, null);
    }

    /** O admitido preenche todos os itens obrigatórios de um CLT e envia para revisão. */
    protected void fillAndSubmitClt(Org org, UUID admittee, UUID admissionId) throws Exception {
        saveForm(org, admittee, admissionId, "PERSONAL_DATA", PERSONAL_FORM).andExpect(status().isOk());
        saveForm(org, admittee, admissionId, "ESOCIAL_DIVERSITY", SENSITIVE_FORM).andExpect(status().isOk());
        saveForm(org, admittee, admissionId, "BENEFITS", BENEFITS_FORM).andExpect(status().isOk());
        saveForm(org, admittee, admissionId, "DEPENDENTS", DEPENDENTS_FORM).andExpect(status().isOk());
        saveForm(org, admittee, admissionId, "BANK_ACCOUNT", BANK_FORM).andExpect(status().isOk());
        for (String code : java.util.List.of("ID_DOCUMENT", "PROOF_OF_ADDRESS", "CIVIL_CERTIFICATE", "ASO")) {
            upload(org, admittee, admissionId, code, code.toLowerCase() + ".pdf", PDF).andExpect(status().isOk());
        }
        postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/acknowledge", org.companyId(),
                itemId(org, admissionId, "PRIVACY_NOTICE")).andExpect(status().isOk());
        postAs(admittee, null, "/api/companies/{c}/my-admission/submit", org.companyId())
                .andExpect(status().isOk());
    }

    /**
     * O RH registra o exame (apto), gera os documentos, a pessoa assina cada um e o RH aprova o que foi enviado
     * (fatia 5: ASO só com apto; documento gerado só aceito pela pessoa).
     */
    protected void generateAndApproveAll(Org org, UUID admittee, UUID admissionId) throws Exception {
        postAs(org.hr(), "{\"result\":\"FIT\"}", "/api/companies/{c}/admissions/{a}/medical-exam/result",
                org.companyId(), admissionId).andExpect(status().isOk());
        postAs(org.hr(), "{}", "/api/companies/{c}/admissions/{a}/documents/generate", org.companyId(), admissionId)
                .andExpect(status().isOk());
        String json = getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), admissionId)
                .andReturn().getResponse().getContentAsString();
        java.util.List<String> toSign = JsonPath.read(json,
                "$.sections[*].items[?(@.awaitingSignature == true)].id");
        for (String id : toSign) {
            postAs(admittee, null, "/api/companies/{c}/my-admission/items/{i}/sign", org.companyId(), id)
                    .andExpect(status().isOk());
        }
        json = getAs(org.hr(), "/api/companies/{c}/admissions/{a}", org.companyId(), admissionId)
                .andReturn().getResponse().getContentAsString();
        java.util.List<String> submitted = JsonPath.read(json, "$.sections[*].items[?(@.status == 'SUBMITTED')].id");
        for (String id : submitted) {
            postAs(org.hr(), null, "/api/companies/{c}/admissions/{a}/items/{i}/approve", org.companyId(),
                    admissionId, id).andExpect(status().isOk());
        }
    }

    protected record Org(UUID companyId, UUID hr, UUID manager, UUID otherManager, UUID member, UUID engineering,
                         UUID managerMembership) {
    }

    protected record Started(UUID admissionId, String link) {
    }
}
