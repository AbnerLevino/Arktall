package com.arktall.admission;

import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.RequirementCatalog;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.company.Company;
import com.arktall.company.CompanyRepository;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Passo A3: catálogo da plataforma lido por todas as empresas apesar do FORCE; escrita da plataforma bloqueada. */
class RequirementCatalogIntegrationTest extends PostgresTestBase {

    @Autowired
    private RequirementCatalog catalog;
    @Autowired
    private CompanyRepository companyRepository;

    @Test
    void eachContractTypeGetsItsOwnChecklistInSectionOrder() {
        UUID companyId = newCompany();

        List<AdmissionRequirement> clt = inCompany(companyId, () -> catalog.forEmploymentType(EmploymentType.CLT));
        List<AdmissionRequirement> intern = inCompany(companyId,
                () -> catalog.forEmploymentType(EmploymentType.INTERN));
        List<AdmissionRequirement> pj = inCompany(companyId,
                () -> catalog.forEmploymentType(EmploymentType.CONTRACTOR));

        assertThat(clt).extracting(AdmissionRequirement::getCode)
                .contains("PERSONAL_DATA", "ASO", "EMPLOYMENT_CONTRACT", "REGISTRATION_SHEET", "DEPENDENTS")
                .doesNotContain("ENROLLMENT_PROOF", "CNPJ_CARD", "SERVICE_AGREEMENT");
        assertThat(intern).extracting(AdmissionRequirement::getCode)
                // O ASO é candidato no estágio: quem decide se entra é o combo (exame opcional, DEC-RH-100).
                .contains("ENROLLMENT_PROOF", "INTERNSHIP_AGREEMENT", "ASO").doesNotContain("EMPLOYMENT_CONTRACT");
        // PJ não é tratado como funcionário: sem ASO, sem dependentes, sem dados para o eSocial
        assertThat(pj).extracting(AdmissionRequirement::getCode)
                .contains("CNPJ_CARD", "SERVICE_AGREEMENT", "BANK_ACCOUNT")
                .doesNotContain("ASO", "DEPENDENTS", "ESOCIAL_DIVERSITY", "REGISTRATION_SHEET");
        assertThat(clt).extracting(AdmissionRequirement::getSection).isSorted();
        assertThat(clt).filteredOn(r -> r.getKind() == RequirementKind.FORM_SECTION)
                .allMatch(r -> r.getFormCode() != null);
        assertThat(clt.get(0).getSection()).isEqualTo(RequirementSection.PERSONAL);
    }

    @Test
    void platformRowsAreReadableUnderForceButTheAppCannotWriteThem() {
        UUID companyId = newCompany();

        assertThat(inCompany(companyId, () -> catalog.forEmploymentType(EmploymentType.CLT))).isNotEmpty();
        // sem empresa no contexto, as linhas da plataforma continuam legíveis (company_id is null)
        assertThat(inTransaction(() -> catalog.forEmploymentType(EmploymentType.CLT))).isNotEmpty();
        assertThatThrownBy(() -> inCompany(companyId, () -> entityManager.createNativeQuery("""
                insert into admission_requirement (id, company_id, code, section, label, help_text, kind, required,
                    sort_order, created_at, document_type_code)
                values (gen_random_uuid(), null, 'PIRATA', 'DOCUMENTS', 'x', 'x', 'FILE', true, 1, now(), 'X')""")
                .executeUpdate())).hasStackTraceContaining("row-level security");
        // UPDATE nas linhas da plataforma não quebra, mas não muda nada: a policy de UPDATE só enxerga a empresa
        Integer updated = inCompany(companyId, () -> entityManager.createNativeQuery(
                "update admission_requirement set label = 'mudou' where company_id is null").executeUpdate());
        assertThat(updated).isZero();
    }

    private UUID newCompany() {
        return companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
    }
}
