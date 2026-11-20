package com.arktall.rh.company.company;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompanyServiceTest {

    private final CompanyRepository companyRepository = mock(CompanyRepository.class);
    private final CompanyService companyService = new CompanyService(companyRepository);

    @Test
    void createsCompanyWithActiveStatus() {
        when(companyRepository.existsByTaxId("11.222.333/0001-81")).thenReturn(false);
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Company company = companyService.create("Arktall Software LTDA", "Arktall", "11.222.333/0001-81");

        assertThat(company.getStatus()).isEqualTo(CompanyStatus.ACTIVE);
        assertThat(company.getTaxId()).isEqualTo("11.222.333/0001-81");
    }

    @Test
    void rejectsInvalidCnpj() {
        assertThatThrownBy(() -> companyService.create("Empresa", null, "00.000.000/0000-00"))
                .isInstanceOf(InvalidTaxIdException.class);

        verify(companyRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateCnpj() {
        when(companyRepository.existsByTaxId("11.222.333/0001-81")).thenReturn(true);

        assertThatThrownBy(() -> companyService.create("Empresa", null, "11.222.333/0001-81"))
                .isInstanceOf(TaxIdAlreadyInUseException.class);

        verify(companyRepository, never()).save(any());
    }

    @Test
    void changesStatusOfExistingCompany() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, "Empresa", null, "11.222.333/0001-81", java.time.Instant.now());
        when(companyRepository.findById(companyId)).thenReturn(java.util.Optional.of(company));
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Company updated = companyService.changeStatus(companyId, CompanyStatus.SUSPENDED);

        assertThat(updated.getStatus()).isEqualTo(CompanyStatus.SUSPENDED);
    }

    @Test
    void rejectsStatusChangeForUnknownCompany() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.findById(companyId)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> companyService.changeStatus(companyId, CompanyStatus.SUSPENDED))
                .isInstanceOf(CompanyNotFoundException.class);
    }
}
