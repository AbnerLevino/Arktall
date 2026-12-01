package com.arktall.company;

import com.arktall.company.exception.CompanyClosedException;
import com.arktall.company.exception.CompanyNotFoundException;
import com.arktall.company.exception.CompanySearchTooShortException;
import com.arktall.company.exception.CompanyStatusUnchangedException;
import com.arktall.company.exception.InvalidTaxIdException;
import com.arktall.company.exception.TaxIdAlreadyInUseException;
import com.arktall.shared.authorization.CompanyRlsContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CompanyService {

    static final String CREATION_REASON = "Empresa cadastrada";

    private final CompanyRepository companyRepository;
    private final CompanyStatusChangeRepository statusChangeRepository;
    private final CompanyRlsContext companyRlsContext;

    public CompanyService(CompanyRepository companyRepository,
                          CompanyStatusChangeRepository statusChangeRepository,
                          CompanyRlsContext companyRlsContext) {
        this.companyRepository = companyRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.companyRlsContext = companyRlsContext;
    }

    /**
     * Cadastra a empresa (nasce {@code ACTIVE}) e grava a primeira linha do histórico de status, com
     * {@code from_status} vazio e o admin que cadastrou como autor. Como {@code POST /api/companies} não tem
     * {@code companyId} na URL, o contexto de RLS da empresa recém-criada é aplicado aqui mesmo.
     */
    
    @Transactional
    public Company create(String legalName, String tradeName, String taxId, UUID platformAdminId) {
        if (!CnpjValidator.isValid(taxId)) {
            throw new InvalidTaxIdException(taxId);
        }
        if (companyRepository.existsByTaxIdAndStatusNot(taxId, CompanyStatus.CLOSED)) {
            throw new TaxIdAlreadyInUseException(taxId);
        }
        Instant now = Instant.now();
        Company company = companyRepository.save(
                new Company(UUID.randomUUID(), legalName, tradeName, taxId, now));
        companyRlsContext.apply(company.getId());
        statusChangeRepository.save(new CompanyStatusChange(UUID.randomUUID(), company.getId(), null,
                company.getStatus(), CREATION_REASON, platformAdminId, now));
        return company;
    }

    /**
     * Muda {@code company.status} e grava, na mesma transação, a linha de histórico em
     * {@code company_status_change} com motivo e autor (DEC-RH-02). Trava a empresa antes de ler o status atual,
     * para que duas mudanças simultâneas não gravem um {@code from_status} errado. {@code CLOSED} é definitivo:
     * nenhuma mudança sai dele — se a empresa voltar, é cadastrada de novo.
     */
    @Transactional
    public Company changeStatus(UUID companyId, CompanyStatus newStatus, String reason, UUID platformAdminId) {
        Company company = companyRepository.findByIdForUpdate(companyId)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
        CompanyStatus previous = company.getStatus();
        if (previous == CompanyStatus.CLOSED) {
            throw new CompanyClosedException(companyId);
        }
        if (previous == newStatus) {
            throw new CompanyStatusUnchangedException(companyId, newStatus);
        }
        Instant now = Instant.now();
        company.changeStatus(newStatus, now);
        statusChangeRepository.save(new CompanyStatusChange(UUID.randomUUID(), companyId, previous, newStatus,
                reason.strip(), platformAdminId, now));
        return companyRepository.save(company);
    }

    public List<CompanyStatusChange> statusHistory(UUID companyId) {
        findById(companyId);
        return statusChangeRepository.findByCompanyIdOrderByChangedAtAsc(companyId);
    }

    static final int SEARCH_MIN_LENGTH = 3;
    static final int SEARCH_MAX_RESULTS = 20;

    /**
     * Busca do Painel Arktall (DEC-RH-43): em vez de listar todas as empresas, procura por nome (razão social ou
     * fantasia) ou pelo começo do CNPJ, com ou sem pontuação. Exige {@value #SEARCH_MIN_LENGTH} caracteres e
     * devolve no máximo {@value #SEARCH_MAX_RESULTS} resultados, em ordem alfabética.
     */
    public List<Company> search(String query) {
        String trimmed = query == null ? "" : query.strip();
        if (trimmed.length() < SEARCH_MIN_LENGTH) {
            throw new CompanySearchTooShortException(SEARCH_MIN_LENGTH);
        }
        String namePattern = "%" + trimmed.toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        // Só busca por CNPJ quando o texto tem algum dígito: um nome como "Padaria" não vira prefixo de CNPJ.
        String taxIdPrefix = trimmed.chars().anyMatch(Character::isDigit)
                ? trimmed.replaceAll("[^0-9A-Za-z]", "").toUpperCase()
                : "";
        return companyRepository.search(namePattern, taxIdPrefix, SEARCH_MAX_RESULTS);
    }

    public Company findById(UUID companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
    }
}
