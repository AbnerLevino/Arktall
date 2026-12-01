package com.arktall.company;

import com.arktall.company.exception.CompanyClosedException;
import com.arktall.company.exception.CompanyNotFoundException;
import com.arktall.company.exception.CompanySearchTooShortException;
import com.arktall.company.exception.CompanyStatusUnchangedException;
import com.arktall.company.exception.InvalidTaxIdException;
import com.arktall.company.exception.TaxIdAlreadyInUseException;
import com.arktall.shared.authorization.CompanyRlsContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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
    private final CompanyStatusChangeRepository statusChangeRepository = mock(CompanyStatusChangeRepository.class);
    private final CompanyRlsContext companyRlsContext = mock(CompanyRlsContext.class);
    private final CompanyService companyService =
            new CompanyService(companyRepository, statusChangeRepository, companyRlsContext);
    private final UUID platformAdminId = UUID.randomUUID();

    @Test
    void searchRejectsTooShortQueries() {
        assertThatThrownBy(() -> companyService.search("  ab "))
                .isInstanceOf(CompanySearchTooShortException.class);
        verify(companyRepository, never()).search(any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void searchByNameEscapesWildcardsAndSkipsTaxIdWhenThereAreNoDigits() {
        companyService.search("Pada_ria 50%");
        // tem dígito ("50"), então também busca por CNPJ; o nome vem com _ e % escapados
        verify(companyRepository).search("%pada\\_ria 50\\%%", "PADARIA50", CompanyService.SEARCH_MAX_RESULTS);

        companyService.search("Padaria");
        verify(companyRepository).search("%padaria%", "", CompanyService.SEARCH_MAX_RESULTS);
    }

    @Test
    void searchByMaskedTaxIdComparesWithoutPunctuation() {
        companyService.search("11.222.333/0001");
        verify(companyRepository).search("%11.222.333/0001%", "112223330001", CompanyService.SEARCH_MAX_RESULTS);
    }

    @Test
    void createsActiveCompanyAndRecordsCreationInStatusHistory() {
        when(companyRepository.existsByTaxIdAndStatusNot("11.222.333/0001-81", CompanyStatus.CLOSED)).thenReturn(false);
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Company company = companyService.create("Arktall LTDA", "Arktall", "11.222.333/0001-81",
                platformAdminId);

        assertThat(company.getStatus()).isEqualTo(CompanyStatus.ACTIVE);
        assertThat(company.getTaxId()).isEqualTo("11.222.333/0001-81");
        verify(companyRlsContext).apply(company.getId());
        ArgumentCaptor<CompanyStatusChange> captor = ArgumentCaptor.forClass(CompanyStatusChange.class);
        verify(statusChangeRepository).save(captor.capture());
        assertThat(captor.getValue().getFromStatus()).isNull();
        assertThat(captor.getValue().getToStatus()).isEqualTo(CompanyStatus.ACTIVE);
        assertThat(captor.getValue().getReason()).isEqualTo(CompanyService.CREATION_REASON);
        assertThat(captor.getValue().getChangedByPlatformAdminId()).isEqualTo(platformAdminId);
    }

    @Test
    void rejectsInvalidCnpj() {
        assertThatThrownBy(() -> companyService.create("Empresa", null, "00.000.000/0000-00", platformAdminId))
                .isInstanceOf(InvalidTaxIdException.class);

        verify(companyRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateCnpj() {
        when(companyRepository.existsByTaxIdAndStatusNot("11.222.333/0001-81", CompanyStatus.CLOSED)).thenReturn(true);

        assertThatThrownBy(() -> companyService.create("Empresa", null, "11.222.333/0001-81", platformAdminId))
                .isInstanceOf(TaxIdAlreadyInUseException.class);

        verify(companyRepository, never()).save(any());
    }

    @Test
    void changesStatusAndRecordsHistoryWithReasonAndAuthor() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, "Empresa", null, "11.222.333/0001-81", java.time.Instant.now());
        when(companyRepository.findByIdForUpdate(companyId)).thenReturn(java.util.Optional.of(company));
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Company updated = companyService.changeStatus(companyId, CompanyStatus.SUSPENDED, "  Suspeita de fraude ",
                platformAdminId);

        assertThat(updated.getStatus()).isEqualTo(CompanyStatus.SUSPENDED);
        ArgumentCaptor<CompanyStatusChange> captor = ArgumentCaptor.forClass(CompanyStatusChange.class);
        verify(statusChangeRepository).save(captor.capture());
        CompanyStatusChange change = captor.getValue();
        assertThat(change.getCompanyId()).isEqualTo(companyId);
        assertThat(change.getFromStatus()).isEqualTo(CompanyStatus.ACTIVE);
        assertThat(change.getToStatus()).isEqualTo(CompanyStatus.SUSPENDED);
        assertThat(change.getReason()).isEqualTo("Suspeita de fraude");
        assertThat(change.getChangedByPlatformAdminId()).isEqualTo(platformAdminId);
        assertThat(change.getChangedAt()).isEqualTo(updated.getUpdatedAt());
    }

    @Test
    void rejectsChangeToTheSameStatus() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, "Empresa", null, "11.222.333/0001-81", java.time.Instant.now());
        when(companyRepository.findByIdForUpdate(companyId)).thenReturn(java.util.Optional.of(company));

        assertThatThrownBy(() -> companyService.changeStatus(companyId, CompanyStatus.ACTIVE, "Motivo",
                platformAdminId))
                .isInstanceOf(CompanyStatusUnchangedException.class);

        verify(statusChangeRepository, never()).save(any());
        verify(companyRepository, never()).save(any());
    }

    @Test
    void closedCompanyCannotChangeStatusAnymore() {
        UUID companyId = UUID.randomUUID();
        Company company = new Company(companyId, "Empresa", null, "11.222.333/0001-81", java.time.Instant.now());
        company.changeStatus(CompanyStatus.CLOSED, java.time.Instant.now());
        when(companyRepository.findByIdForUpdate(companyId)).thenReturn(java.util.Optional.of(company));

        assertThatThrownBy(() -> companyService.changeStatus(companyId, CompanyStatus.ACTIVE, "Voltou a operar",
                platformAdminId))
                .isInstanceOf(CompanyClosedException.class);

        verify(statusChangeRepository, never()).save(any());
    }

    @Test
    void rejectsStatusChangeForUnknownCompany() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.findByIdForUpdate(companyId)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> companyService.changeStatus(companyId, CompanyStatus.SUSPENDED, "Motivo",
                platformAdminId))
                .isInstanceOf(CompanyNotFoundException.class);

        verify(statusChangeRepository, never()).save(any());
    }
}
